package com.laserorder.backend.service.impl;

import com.laserorder.backend.dto.response.SvgAnalysisResponse;
import com.laserorder.backend.service.SvgAnalysisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.batik.anim.dom.SAXSVGDocumentFactory;
import org.apache.batik.util.XMLResourceDescriptor;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class SvgAnalysisServiceImpl implements SvgAnalysisService {

    private static final double MIN_LASER_LINE_WIDTH_MM = 0.3; // FIX: 0.2 → 0.3mm giới hạn vật lý thực tế
    private static final double DEFAULT_STROKE_WIDTH_PX = 1.0;

    @Override
    public SvgAnalysisResponse analyzeSvg(byte[] svgContent) {
        try {
            String parser = XMLResourceDescriptor.getXMLParserClassName();
            SAXSVGDocumentFactory factory = new SAXSVGDocumentFactory(parser);
            Document doc = factory.createDocument(null, new ByteArrayInputStream(svgContent));
            Element svgElement = doc.getDocumentElement();

            // 1. Get ViewBox / Dimensions
            ViewBox viewBox = extractViewBox(svgElement);

            // 2. Traversal Metrics
            AnalysisContext context = new AnalysisContext();
            traverse(svgElement, context);

            // 3. Complexity & Density
            // FIX: dùng paths/area * 1000 (paths per 1000px²) thay vì nodes/area
            double area = viewBox.width * viewBox.height;
            double density = area > 0 ? (context.totalPaths / area) * 1000.0 : 0;
            String complexity = classifyComplexity(density);

            // 4. Scaling for Laser line
            double minStroke = context.minStrokeWidth == Double.MAX_VALUE
                    ? DEFAULT_STROKE_WIDTH_PX
                    : context.minStrokeWidth;

            // minStroke (px) * (sizeMm / viewBoxPx) >= MIN_LASER_LINE_WIDTH_MM
            // → sizeMm >= MIN_LASER_LINE_WIDTH_MM * viewBoxPx / minStroke
            double recommendedWidth  = Math.ceil((MIN_LASER_LINE_WIDTH_MM * viewBox.width)  / minStroke);
            double recommendedHeight = Math.ceil((MIN_LASER_LINE_WIDTH_MM * viewBox.height) / minStroke);

            return SvgAnalysisResponse.builder()
                    .totalPaths(context.totalPaths)
                    .totalNodes(context.totalNodes)
                    .minStrokeWidthPx(minStroke)
                    .aspectRatio(viewBox.height > 0 ? viewBox.width / viewBox.height : 0)
                    .density(density)
                    .complexity(complexity)
                    .recommendedMinWidthMm(recommendedWidth)
                    .recommendedMinHeightMm(recommendedHeight)
                    .build();

        } catch (Exception e) {
            log.error("Error analyzing SVG: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to analyze SVG file", e);
        }
    }

    // ─── TRAVERSE ────────────────────────────────────────────────────────────

    private void traverse(Node node, AnalysisContext context) {
        if (node.getNodeType() != Node.ELEMENT_NODE) return;

        Element el = (Element) node;
        String tagName = el.getTagName().toLowerCase();

        if (isVectorElement(tagName)) {
            context.totalPaths++;

            if ("path".equals(tagName)) {
                // Count nodes từ path commands
                String d = el.getAttribute("d");
                context.totalNodes += countPathNodes(d);

                // FIX: vtracer xuất SVG dùng fill thay vì stroke-width
                // → thử lấy stroke-width trước, nếu không có thì estimate từ bounding box
                double sw = extractStrokeWidth(el);
                if (sw == DEFAULT_STROKE_WIDTH_PX) {
                    // không có stroke-width attribute → estimate từ bounding box path
                    double estimated = estimatePathWidthFromBoundingBox(d);
                    if (estimated > 0) sw = estimated;
                }
                if (sw > 0 && sw < context.minStrokeWidth) {
                    context.minStrokeWidth = sw;
                }
            }
            // FIX: non-path shapes (rect/circle/ellipse...) KHÔNG count vào totalNodes
            // vì chúng không có path commands → tránh làm sai density
        }

        NodeList children = el.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            traverse(children.item(i), context);
        }
    }

    // ─── HELPERS ─────────────────────────────────────────────────────────────

    private boolean isVectorElement(String tag) {
        return tag.matches("path|line|rect|circle|ellipse|polygon|polyline");
    }

    private int countPathNodes(String d) {
        if (d == null || d.isBlank()) return 0;
        Pattern p = Pattern.compile("[MLHVCSQTAZ]", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(d);
        int count = 0;
        while (m.find()) count++;
        return count;
    }

    private double extractStrokeWidth(Element el) {
        // Ưu tiên 1: attribute stroke-width
        String swAttr = el.getAttribute("stroke-width");
        if (swAttr != null && !swAttr.isBlank()) {
            try {
                return Double.parseDouble(swAttr.replaceAll("[^0-9.]", ""));
            } catch (Exception ignored) {}
        }

        // Ưu tiên 2: style inline
        String style = el.getAttribute("style");
        if (style != null && style.contains("stroke-width")) {
            Pattern p = Pattern.compile("stroke-width\\s*:\\s*([0-9.]+)");
            Matcher m = p.matcher(style);
            if (m.find()) {
                try {
                    return Double.parseDouble(m.group(1));
                } catch (Exception ignored) {}
            }
        }

        return DEFAULT_STROKE_WIDTH_PX;
    }

    /**
     * FIX: vtracer dùng fill thay vì stroke, không có stroke-width.
     * Ước tính "độ dày" của path bằng cạnh ngắn nhất của bounding box.
     * Path càng mảnh → bounding box càng hẹp ở 1 chiều.
     */
    private double estimatePathWidthFromBoundingBox(String d) {
        if (d == null || d.isBlank()) return DEFAULT_STROKE_WIDTH_PX;

        List<Double> xs = new ArrayList<>();
        List<Double> ys = new ArrayList<>();

        // Parse tọa độ tuyệt đối từ path data
        Pattern coordPattern = Pattern.compile(
            "([MLCSQTAHVmlhvcsqta])\\s*([^MLCSQTAHVmlhvcsqtaZz]*)"
        );
        Matcher m = coordPattern.matcher(d);

        while (m.find()) {
            String coords = m.group(2).trim();
            if (coords.isEmpty()) continue;

            String[] nums = coords.split("[\\s,]+");
            for (int i = 0; i + 1 < nums.length; i += 2) {
                try {
                    xs.add(Double.parseDouble(nums[i]));
                    ys.add(Double.parseDouble(nums[i + 1]));
                } catch (Exception ignored) {}
            }
        }

        if (xs.isEmpty() || ys.isEmpty()) return DEFAULT_STROKE_WIDTH_PX;

        double minX = xs.stream().mapToDouble(Double::doubleValue).min().orElse(0);
        double maxX = xs.stream().mapToDouble(Double::doubleValue).max().orElse(1);
        double minY = ys.stream().mapToDouble(Double::doubleValue).min().orElse(0);
        double maxY = ys.stream().mapToDouble(Double::doubleValue).max().orElse(1);

        double bboxW = maxX - minX;
        double bboxH = maxY - minY;

        // Cạnh ngắn nhất = ước tính độ dày của nét
        double minEdge = Math.min(bboxW, bboxH);

        // Nếu bounding box quá lớn (path là hình dạng lớn, không phải nét mảnh)
        // → không dùng làm minStroke
        return minEdge > 0 ? minEdge : DEFAULT_STROKE_WIDTH_PX;
    }

    private ViewBox extractViewBox(Element svg) {
        String vb = svg.getAttribute("viewBox");
        if (vb != null && !vb.isBlank()) {
            String[] parts = vb.trim().split("[\\s,]+");
            if (parts.length == 4) {
                return new ViewBox(
                    Double.parseDouble(parts[2]),
                    Double.parseDouble(parts[3])
                );
            }
        }
        // Fallback: width/height attribute
        try {
            double w = Double.parseDouble(svg.getAttribute("width").replaceAll("[^0-9.]", ""));
            double h = Double.parseDouble(svg.getAttribute("height").replaceAll("[^0-9.]", ""));
            return new ViewBox(w, h);
        } catch (Exception e) {
            log.warn("Could not parse SVG dimensions, using fallback 100x100");
            return new ViewBox(100, 100);
        }
    }

    /**
     * FIX: threshold mới theo paths per 1000px²
     * SPARSE     < 0.5  → ảnh đơn giản, logo, chữ lớn
     * NORMAL   0.5 - 2  → portrait, hình đơn giản
     * DENSE    2.0 - 5  → phong cảnh, chi tiết vừa
     * VERY_DENSE >= 5   → texture dày, ảnh chụp thực tế
     */
    private String classifyComplexity(double density) {
        if (density < 0.5) return "SPARSE";
        if (density < 2.0) return "NORMAL";
        if (density < 5.0) return "DENSE";
        return "VERY_DENSE";
    }

    // ─── INNER CLASSES ───────────────────────────────────────────────────────

    private static class ViewBox {
        double width, height;
        ViewBox(double w, double h) { this.width = w; this.height = h; }
    }

    private static class AnalysisContext {
        int    totalPaths     = 0;
        int    totalNodes     = 0;
        double minStrokeWidth = Double.MAX_VALUE;
    }
}