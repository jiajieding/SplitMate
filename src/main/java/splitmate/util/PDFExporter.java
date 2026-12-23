package splitmate.util;

import java.io.File;
import java.io.OutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.YearMonth;
import java.util.Map;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.Font;
import com.lowagie.text.Element;
import java.awt.Color;
import com.lowagie.text.pdf.PdfPCell;

public class PDFExporter {

	public static void export(File file, String houseName, YearMonth month, BigDecimal total,
			Map<String, BigDecimal> categories, Map<String, BigDecimal> contributions)
			throws IOException, DocumentException {

		Document document = new Document(PageSize.A4);

		try (OutputStream out = Files.newOutputStream(file.toPath(), StandardOpenOption.CREATE_NEW,
				StandardOpenOption.WRITE)) {

			PdfWriter.getInstance(document, out);

			document.open();

			try {

				document.add(new Paragraph("SplitMate - Monthly Financial Report",
						FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18)));

				document.add(new Paragraph("House: " + houseName));

				document.add(new Paragraph("Month: " + month));

				document.add(new Paragraph(String.format("Total Spending: RM%.2f", total)));

				document.add(new Paragraph(" "));

				document.add(new Paragraph("Category Breakdown", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
				PdfPTable categoryTable = new PdfPTable(2);
				document.add(new Paragraph(" "));
				categoryTable.setWidthPercentage(100);

				categoryTable.addCell(createHeaderCell("Category"));
				categoryTable.addCell(createHeaderCell("Amount (RM)"));
				int rowIndex = 0;
				for (Map.Entry<String, BigDecimal> entry : categories.entrySet()) {

					categoryTable.addCell(createDataCell(entry.getKey(), rowIndex % 2 != 0));

					categoryTable.addCell(createDataCell(
					    String.format("%.2f", entry.getValue()), rowIndex % 2 != 0));
					rowIndex++;
				}

				document.add(categoryTable);

				document.add(new Paragraph(" "));

				document.add(
						new Paragraph("Housemate Contributions", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));

				PdfPTable contributionTable = new PdfPTable(2);
				document.add(new Paragraph(" "));
				contributionTable.setWidthPercentage(100);

				contributionTable.addCell(createHeaderCell("Member"));
				contributionTable.addCell(createHeaderCell("Amount Paid (RM)"));

				for (Map.Entry<String, BigDecimal> entry : contributions.entrySet()) {

					contributionTable.addCell(createDataCell(entry.getKey(), false));

					contributionTable.addCell(createDataCell(
					    String.format("%.2f", entry.getValue()), false));
				}

				document.add(contributionTable);

	        } finally {
	            document.close();
	        }
	    }
	}

	    // Styling methods start here
	    private static PdfPCell createHeaderCell(String text) {

		    Font font = FontFactory.getFont(
		            FontFactory.HELVETICA_BOLD, 11, Color.WHITE);

		    PdfPCell cell = new PdfPCell(new Paragraph(text, font));

		    cell.setBackgroundColor(new Color(31, 78, 121));
		    cell.setHorizontalAlignment(Element.ALIGN_LEFT);
		    cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
		    cell.setPadding(9);
		    cell.setBorderColor(Color.WHITE);

		    return cell;
		}

		private static PdfPCell createDataCell(String text, boolean alternate) {

		    Font font = FontFactory.getFont(
		            FontFactory.HELVETICA, 10, new Color(45, 55, 72));

		    PdfPCell cell = new PdfPCell(new Paragraph(text, font));

		    cell.setBackgroundColor(
		            alternate ? new Color(235, 242, 250) : Color.WHITE);

		    cell.setPadding(8);
		    cell.setBorderColor(new Color(210, 218, 228));
		    cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

		    return cell;
		}
	}