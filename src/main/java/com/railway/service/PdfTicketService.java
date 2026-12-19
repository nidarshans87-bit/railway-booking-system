package com.railway.service;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.railway.model.Booking;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;

@Service
public class PdfTicketService {

    public byte[] generateTicketPdf(Booking booking) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            Font warningFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, Color.WHITE);
            PdfPTable banner = new PdfPTable(1);
            banner.setWidthPercentage(100);
            PdfPCell bannerCell = new PdfPCell(new Phrase("DEMO TICKET - NOT VALID FOR RAILWAY TRAVEL.", warningFont));
            bannerCell.setBackgroundColor(new Color(192, 57, 43));
            bannerCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            bannerCell.setPadding(10);
            banner.addCell(bannerCell);
            document.add(banner);

            document.add(new Paragraph(" "));

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(15, 44, 89));
            Paragraph title = new Paragraph("RailConnect Demo E-Ticket", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);

            Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.GRAY);
            Paragraph sub = new Paragraph("Automated Demo Railway Reservation System", subFont);
            sub.setAlignment(Element.ALIGN_CENTER);
            document.add(sub);
            document.add(new Paragraph(" "));

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
            Font boldCellFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.BLACK);

            PdfPTable detailsTable = new PdfPTable(2);
            detailsTable.setWidthPercentage(100);
            detailsTable.setWidths(new float[]{1.2f, 2.5f});

            addDetailRow(detailsTable, "Booking Reference", booking.getBookingReference(), boldCellFont, boldCellFont);
            addDetailRow(detailsTable, "Booking Status", String.valueOf(booking.getStatus()), boldCellFont, boldCellFont);
            addDetailRow(detailsTable, "Train Number & Name",
                    (booking.getTrainNumber() != null ? booking.getTrainNumber() : "-") + " - "
                            + (booking.getTrainName() != null ? booking.getTrainName() : "-"),
                    boldCellFont, cellFont);
            addDetailRow(detailsTable, "Route", booking.getSource() + " -> " + booking.getDestination(), boldCellFont, cellFont);
            addDetailRow(detailsTable, "Journey Date", booking.getJourneyDate(), boldCellFont, cellFont);
            addDetailRow(detailsTable, "Class & Quota", booking.getTravelClass() + " / " + booking.getQuota(), boldCellFont, cellFont);
            addDetailRow(detailsTable, "Total Fare Paid (Demo)", String.format("INR %.2f", booking.getTotalFare()), boldCellFont, boldCellFont);
            document.add(detailsTable);

            document.add(new Paragraph(" "));
            Paragraph paxHeading = new Paragraph("Passenger Details", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(15, 44, 89)));
            document.add(paxHeading);
            document.add(new Paragraph(" "));

            PdfPTable paxTable = new PdfPTable(5);
            paxTable.setWidthPercentage(100);
            paxTable.setWidths(new float[]{0.6f, 2.2f, 0.8f, 1.0f, 1.4f});

            String[] headers = {"#", "Passenger Name", "Age", "Gender", "Berth / Seat"};
            for (String h : headers) {
                PdfPCell hc = new PdfPCell(new Phrase(h, headerFont));
                hc.setBackgroundColor(new Color(15, 44, 89));
                hc.setPadding(7);
                paxTable.addCell(hc);
            }

            int idx = 1;
            for (Booking.BookingPassenger p : booking.getPassengers()) {
                paxTable.addCell(createCell(String.valueOf(idx++), cellFont));
                paxTable.addCell(createCell(p.getFullName(), boldCellFont));
                paxTable.addCell(createCell(String.valueOf(p.getAge()), cellFont));
                paxTable.addCell(createCell(p.getGender(), cellFont));
                String seatInfo = p.getAssignedCoachSeat() != null
                        ? p.getAssignedCoachSeat() + " (" + p.getBerthPreference() + ")"
                        : p.getBerthPreference();
                paxTable.addCell(createCell(seatInfo, cellFont));
            }
            document.add(paxTable);

            document.add(new Paragraph(" "));
            Paragraph footer = new Paragraph(
                    "Note: This is an automated demo reservation ticket generated for academic/DevOps demonstration. "
                            + "DEMO TICKET - NOT VALID FOR RAILWAY TRAVEL.",
                    subFont);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to generate PDF ticket: " + ex.getMessage(), ex);
        }
    }

    private void addDetailRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell lCell = createCell(label, labelFont);
        lCell.setBackgroundColor(new Color(241, 245, 249));
        table.addCell(lCell);
        table.addCell(createCell(value != null ? value : "-", valueFont));
    }

    private PdfPCell createCell(String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setPadding(7);
        return cell;
    }
}
