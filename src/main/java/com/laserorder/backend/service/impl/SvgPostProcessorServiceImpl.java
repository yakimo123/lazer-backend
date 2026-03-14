package com.laserorder.backend.service.impl;

import com.laserorder.backend.service.SvgPostProcessorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
class SvgPostProcessorServiceImpl implements SvgPostProcessorService {

    // Regex to find <svg ... > tag
    private static final Pattern SVG_TAG_PATTERN = Pattern.compile(
        "(<svg[^>]*>)", Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    // Regex to check if viewBox already exists
    private static final Pattern VIEWBOX_PATTERN = Pattern.compile(
        "viewBox\\s*=\\s*\"[^\"]*\"", Pattern.CASE_INSENSITIVE
    );

    // Regex to extract width attribute (e.g. width="512" or width="512px")
    private static final Pattern WIDTH_PATTERN = Pattern.compile(
        "width\\s*=\\s*\"([\\d.]+)(?:px)?\"", Pattern.CASE_INSENSITIVE
    );

    // Regex to extract height attribute
    private static final Pattern HEIGHT_PATTERN = Pattern.compile(
        "height\\s*=\\s*\"([\\d.]+)(?:px)?\"", Pattern.CASE_INSENSITIVE
    );

    @Override
    public void ensurePhysicalDimensions(Path svgPath, String dimensions) {
        try {
            String svgContent = Files.readString(svgPath, StandardCharsets.UTF_8);

            Matcher svgTagMatcher = SVG_TAG_PATTERN.matcher(svgContent);
            if (!svgTagMatcher.find()) {
                log.warn("No <svg> tag found in file: {}", svgPath);
                return;
            }

            String svgTag = svgTagMatcher.group(1);

            // Extract original width and height (in pixels) from the <svg> tag
            Matcher widthMatcher = WIDTH_PATTERN.matcher(svgTag);
            Matcher heightMatcher = HEIGHT_PATTERN.matcher(svgTag);

            if (!widthMatcher.find() || !heightMatcher.find()) {
                log.warn("Cannot find width/height in SVG tag, skipping physical dimension injection: {}", svgPath);
                return;
            }

            String origWidth = widthMatcher.group(1);
            String origHeight = heightMatcher.group(1);

            String modifiedSvgTag = svgTag;

            // If viewBox is missing, inject it using original pixel dimensions
            if (!VIEWBOX_PATTERN.matcher(modifiedSvgTag).find()) {
                String viewBoxAttr = String.format(" viewBox=\"0 0 %s %s\"", origWidth, origHeight);
                modifiedSvgTag = modifiedSvgTag.replace(">", viewBoxAttr + ">");
            }

            // Parse target physical dimensions (e.g. "500x500")
            String[] dimParts = dimensions.toLowerCase().split("x");
            String targetW = dimParts[0].trim();
            String targetH = dimParts[1].trim();

            // Replace pixel width/height with physical width/height in mm
//            modifiedSvgTag = modifiedSvgTag.replaceFirst("width\\s*=\\s*\"[^\"]*\"", "width=\"" + targetW + "mm\"");
//            modifiedSvgTag = modifiedSvgTag.replaceFirst("height\\s*=\\s*\"[^\"]*\"", "height=\"" + targetH + "mm\"");

            // REMOVE width and height attributes
            modifiedSvgTag = modifiedSvgTag.replaceAll("\\swidth\\s*=\\s*\"[^\"]*\"", "");
            modifiedSvgTag = modifiedSvgTag.replaceAll("\\sheight\\s*=\\s*\"[^\"]*\"", "");

            String fixedContent = svgContent.replace(svgTag, modifiedSvgTag);
            Files.writeString(svgPath, fixedContent, StandardCharsets.UTF_8);

            log.info("Injected physical dimensions {}x{}mm into SVG: {}", targetW, targetH, svgPath);

        } catch (Exception e) {
            log.error("Failed to post-process SVG physical dimensions: {}", e.getMessage(), e);
            throw new RuntimeException("SVG post-processing failed", e);
        }
    }
}
