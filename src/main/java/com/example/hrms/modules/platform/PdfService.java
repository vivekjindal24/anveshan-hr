package com.example.hrms.modules.platform;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Service
public class PdfService {

    private static final float MARGIN = 56f;
    private static final float LEADING = 16f;
    private static final float FONT_SIZE = 11f;
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public byte[] render(String title, String text) {
        title = sanitize(title);
        text = sanitize(text);
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDDocumentInformation information = document.getDocumentInformation();
            information.setTitle(title);
            information.setAuthor("HRMS Workspace");
            information.setCreator("HRMS Workspace");
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            PDPageContentStream stream = new PDPageContentStream(document, page);
            float y = writeHeader(stream, page, title);
            for (String line : wrap(text, PDType1Font.HELVETICA, FONT_SIZE, page.getMediaBox().getWidth() - MARGIN * 2)) {
                if (y < MARGIN + LEADING) {
                    stream.close();
                    page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    stream = new PDPageContentStream(document, page);
                    y = page.getMediaBox().getHeight() - MARGIN;
                }
                stream.beginText();
                stream.setFont(PDType1Font.HELVETICA, FONT_SIZE);
                stream.newLineAtOffset(MARGIN, y);
                stream.showText(line);
                stream.endText();
                y -= LEADING;
            }
            stream.close();
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to render PDF", exception);
        }
    }

    public byte[] appendSignature(byte[] pdf, String signer, String email, LocalDateTime signedAt, String ipAddress) {
        try (PDDocument document = PDDocument.load(new ByteArrayInputStream(pdf));
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                float y = page.getMediaBox().getHeight() - MARGIN;
                stream.beginText();
                stream.setFont(PDType1Font.HELVETICA_BOLD, 14);
                stream.newLineAtOffset(MARGIN, y);
                stream.showText("Electronic signature certificate");
                stream.endText();
                y -= 30;
                List<String> lines = List.of(
                        "Signed by: " + signer,
                        "Recipient email: " + email,
                        "Signed at: " + TIMESTAMP.format(signedAt) + " UTC",
                        "Source IP: " + (ipAddress == null || ipAddress.isBlank() ? "not recorded" : ipAddress),
                        "Consent: I agree that this electronic signature is legally binding.",
                        "Document hash at signature time is recorded in the HRMS audit trail."
                );
                for (String line : lines) {
                    stream.beginText();
                    stream.setFont(PDType1Font.HELVETICA, FONT_SIZE);
                    stream.newLineAtOffset(MARGIN, y);
                    stream.showText(sanitize(line));
                    stream.endText();
                    y -= LEADING;
                }
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to append signature to PDF", exception);
        }
    }

    private float writeHeader(PDPageContentStream stream, PDPage page, String title) throws IOException {
        float y = page.getMediaBox().getHeight() - MARGIN;
        stream.beginText();
        stream.setFont(PDType1Font.HELVETICA_BOLD, 18);
        stream.newLineAtOffset(MARGIN, y);
        stream.showText(title);
        stream.endText();
        return y - 32;
    }

    private String sanitize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\t", "    ").replaceAll("[^\\x20-\\x7E\\n]", "?");
    }

    private List<String> wrap(String text, PDType1Font font, float fontSize, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.replace("\r", "").split("\n", -1)) {
            if (paragraph.isBlank()) {
                lines.add("");
                continue;
            }
            StringBuilder current = new StringBuilder();
            for (String word : paragraph.trim().split("\\s+")) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (font.getStringWidth(candidate) / 1000 * fontSize > maxWidth && !current.isEmpty()) {
                    lines.add(current.toString());
                    current = new StringBuilder(word);
                } else {
                    current = new StringBuilder(candidate);
                }
            }
            if (!current.isEmpty()) {
                lines.add(current.toString());
            }
        }
        return lines;
    }
}
