package com.stridex.service;

import com.stridex.exception.FileSizeExceededException;
import com.stridex.exception.InvalidGpxException;
import com.stridex.model.ParsedGpx;
import com.stridex.model.TrackPoint;
import com.stridex.util.HaversineCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class GpxParserService {

    private final long maxFileBytes;

    public GpxParserService(@Value("${app.gpx.max-file-bytes:5242880}") long maxFileBytes) {
        this.maxFileBytes = maxFileBytes;
    }

    public ParsedGpx parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidGpxException("GPX file must not be empty");
        }
        if (file.getSize() > maxFileBytes) {
            throw new FileSizeExceededException(
                    "GPX file size exceeds the maximum limit of " + (maxFileBytes / (1024 * 1024)) + " MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename != null && !originalFilename.isBlank()
                && !originalFilename.toLowerCase(Locale.ROOT).endsWith(".gpx")) {
            throw new InvalidGpxException("Invalid file extension; expected a .gpx file");
        }

        try (InputStream inputStream = file.getInputStream()) {
            byte[] bytes = inputStream.readAllBytes();
            if (bytes.length == 0) {
                throw new InvalidGpxException("GPX file must not be empty");
            }
            if (bytes.length > maxFileBytes) {
                throw new FileSizeExceededException(
                        "GPX file size exceeds the maximum limit of " + (maxFileBytes / (1024 * 1024)) + " MB");
            }
            return parseXmlBytes(bytes);
        } catch (IOException ex) {
            throw new InvalidGpxException("Failed to read uploaded GPX file", ex);
        }
    }

    public ParsedGpx parseXmlBytes(byte[] xmlBytes) {
        if (xmlBytes == null || xmlBytes.length == 0) {
            throw new InvalidGpxException("GPX content must not be empty");
        }

        Document document = parseSecureXml(xmlBytes);
        Element root = document.getDocumentElement();
        if (root == null || !"gpx".equalsIgnoreCase(localOrTagName(root))) {
            throw new InvalidGpxException("Invalid GPX file: root element must be <gpx>");
        }

        String trackName = extractTrackName(root);
        NodeList trkptNodes = root.getElementsByTagNameNS("*", "trkpt");
        if (trkptNodes.getLength() == 0) {
            trkptNodes = root.getElementsByTagName("trkpt");
        }
        if (trkptNodes.getLength() < 2) {
            throw new InvalidGpxException("GPX file must contain at least 2 trackpoints (<trkpt>)");
        }

        List<TrackPoint> points = new ArrayList<>(trkptNodes.getLength());
        Instant previousTime = null;
        for (int i = 0; i < trkptNodes.getLength(); i++) {
            Node node = trkptNodes.item(i);
            if (node.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            TrackPoint point = parseTrackPoint((Element) node, i);
            if (previousTime != null && point.timestamp().isBefore(previousTime)) {
                throw new InvalidGpxException("GPX trackpoint timestamps must be in chronological order");
            }
            previousTime = point.timestamp();
            points.add(point);
        }

        if (points.size() < 2) {
            throw new InvalidGpxException("GPX file must contain at least 2 valid trackpoints");
        }

        return new ParsedGpx(trackName, List.copyOf(points), points.getFirst().timestamp());
    }

    private TrackPoint parseTrackPoint(Element element, int index) {
        String latStr = element.getAttribute("lat");
        String lonStr = element.getAttribute("lon");
        if (latStr == null || latStr.isBlank() || lonStr == null || lonStr.isBlank()) {
            throw new InvalidGpxException("Trackpoint #" + (index + 1) + " is missing lat/lon attributes");
        }

        double lat;
        double lon;
        try {
            lat = Double.parseDouble(latStr.trim());
            lon = Double.parseDouble(lonStr.trim());
            HaversineCalculator.validateCoordinates(lat, lon);
        } catch (IllegalArgumentException ex) {
            throw new InvalidGpxException("Invalid coordinates at trackpoint #" + (index + 1), ex);
        }

        String timeText = getChildText(element, "time");
        if (timeText == null || timeText.isBlank()) {
            throw new InvalidGpxException("Trackpoint #" + (index + 1) + " is missing a <time> element");
        }
        Instant timestamp = parseTimestamp(timeText.trim(), index);

        Double elevation = null;
        String eleText = getChildText(element, "ele");
        if (eleText != null && !eleText.isBlank()) {
            try {
                elevation = Double.parseDouble(eleText.trim());
                if (Double.isNaN(elevation) || Double.isInfinite(elevation)) {
                    throw new InvalidGpxException("Invalid elevation value at trackpoint #" + (index + 1));
                }
            } catch (NumberFormatException ex) {
                throw new InvalidGpxException("Invalid elevation value at trackpoint #" + (index + 1), ex);
            }
        }

        return new TrackPoint(lat, lon, elevation, timestamp);
    }

    private Instant parseTimestamp(String raw, int index) {
        try {
            return Instant.parse(raw);
        } catch (DateTimeParseException ignored) {
            try {
                return OffsetDateTime.parse(raw).toInstant();
            } catch (DateTimeParseException ex) {
                throw new InvalidGpxException(
                        "Invalid ISO-8601 timestamp '" + raw + "' at trackpoint #" + (index + 1), ex);
            }
        }
    }

    private String extractTrackName(Element root) {
        NodeList trkNodes = root.getElementsByTagNameNS("*", "trk");
        if (trkNodes.getLength() == 0) {
            trkNodes = root.getElementsByTagName("trk");
        }
        if (trkNodes.getLength() > 0 && trkNodes.item(0) instanceof Element trkElement) {
            String name = getChildText(trkElement, "name");
            if (name != null && !name.isBlank()) {
                return name.trim();
            }
        }
        return null;
    }

    private String getChildText(Element parent, String tagName) {
        NodeList children = parent.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child.getNodeType() == Node.ELEMENT_NODE
                    && tagName.equalsIgnoreCase(localOrTagName((Element) child))) {
                return child.getTextContent();
            }
        }
        return null;
    }

    private String localOrTagName(Element element) {
        return element.getLocalName() != null ? element.getLocalName() : element.getTagName();
    }

    private Document parseSecureXml(byte[] xmlBytes) {
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setExpandEntityReferences(false);

            DocumentBuilder builder = factory.newDocumentBuilder();
            builder.setErrorHandler(null);
            return builder.parse(new ByteArrayInputStream(xmlBytes));
        } catch (ParserConfigurationException | SAXException | IOException ex) {
            throw new InvalidGpxException("Malformed GPX XML file: " + ex.getMessage(), ex);
        }
    }
}
