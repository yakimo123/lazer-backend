package com.laserorder.backend.service.impl;

import com.laserorder.backend.service.SvgPostProcessorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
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
    public void ensureViewBox(Path svgPath) {
        try {
            String svgContent = Files.readString(svgPath, StandardCharsets.UTF_8);

            Matcher svgTagMatcher = SVG_TAG_PATTERN.matcher(svgContent);
            if (!svgTagMatcher.find()) {
                log.warn("No <svg> tag found in file: {}", svgPath);
                return;
            }

            String svgTag = svgTagMatcher.group(1);

            // If viewBox already exists, nothing to do
            if (VIEWBOX_PATTERN.matcher(svgTag).find()) {
                log.info("SVG already has viewBox, skipping post-processing: {}", svgPath);
                return;
            }

            // Extract width and height from the <svg> tag
            Matcher widthMatcher = WIDTH_PATTERN.matcher(svgTag);
            Matcher heightMatcher = HEIGHT_PATTERN.matcher(svgTag);

            if (!widthMatcher.find() || !heightMatcher.find()) {
                log.warn("Cannot find width/height in SVG tag, skipping viewBox injection: {}", svgPath);
                return;
            }

            String width = widthMatcher.group(1);
            String height = heightMatcher.group(1);

            // Inject viewBox="0 0 {width} {height}" right before the closing >
            String viewBoxAttr = String.format(" viewBox=\"0 0 %s %s\"", width, height);
            String fixedSvgTag = svgTag.replace(">", viewBoxAttr + ">");

            String fixedContent = svgContent.replace(svgTag, fixedSvgTag);
            Files.writeString(svgPath, fixedContent, StandardCharsets.UTF_8);

            log.info("Injected viewBox=\"0 0 {} {}\" into SVG: {}", width, height, svgPath);

        } catch (IOException e) {
            log.error("Failed to post-process SVG file: {}", e.getMessage(), e);
            throw new RuntimeException("SVG post-processing failed", e);
        }
    }
}
