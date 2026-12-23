package splitmate.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;
import java.io.File;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import javax.swing.filechooser.FileNameExtensionFilter;
import com.lowagie.text.DocumentException;
import splitmate.util.PDFExporter;
import splitmate.util.Session;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import splitmate.controller.ReportController;
import splitmate.util.ValidationException;

public class ReportsFrame extends JDialog {

	private final ReportController controller = new ReportController();

	private final JComboBox<YearMonth> monthBox = new JComboBox<>();

	private final JLabel totalLabel = new JLabel("RM0.00", JLabel.CENTER);

	private final DefaultTableModel categoryModel = createTableModel("Category", "Amount (RM)");

	private final DefaultTableModel contributionModel = createTableModel("Member", "Amount Paid (RM)");

	public ReportsFrame(JFrame parent) {

		super(parent, "SplitMate - Monthly Reports", true);

		setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
		setSize(800, 550);
		setLocationRelativeTo(parent);

		JPanel root = new JPanel(new BorderLayout(10, 15));

		root.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

		JPanel filterPanel = new JPanel(new FlowLayout());

		filterPanel.add(new JLabel("Select Month:"));

		for (int i = 0; i < 12; i++) {
			monthBox.addItem(YearMonth.now().minusMonths(i));
		}

		filterPanel.add(monthBox);

		JButton generateButton = new JButton("Generate Report");
		filterPanel.add(generateButton);

		root.add(filterPanel, BorderLayout.NORTH);

		JPanel summaryPanel = new JPanel(new BorderLayout());

		summaryPanel.setBorder(BorderFactory.createTitledBorder("Monthly Total Spending"));

		totalLabel.setFont(new Font("Arial", Font.BOLD, 28));

		summaryPanel.add(totalLabel, BorderLayout.CENTER);

		JTable categoryTable = new JTable(categoryModel);
		JTable contributionTable = new JTable(contributionModel);

		categoryTable.setFillsViewportHeight(true);
		contributionTable.setFillsViewportHeight(true);

		JScrollPane categoryScroll = new JScrollPane(categoryTable);

		categoryScroll.setBorder(BorderFactory.createTitledBorder("Category Breakdown"));

		JScrollPane contributionScroll = new JScrollPane(contributionTable);

		contributionScroll.setBorder(BorderFactory.createTitledBorder("Housemate Contributions"));

		JPanel tablesPanel = new JPanel(new GridLayout(1, 2, 10, 10));

		tablesPanel.add(categoryScroll);
		tablesPanel.add(contributionScroll);

		JPanel contentPanel = new JPanel(new BorderLayout(10, 10));

		contentPanel.add(summaryPanel, BorderLayout.NORTH);
		contentPanel.add(tablesPanel, BorderLayout.CENTER);

		root.add(contentPanel, BorderLayout.CENTER);
		JButton exportButton = new JButton("Export PDF");
		JButton closeButton = new JButton("Close");

		JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

		bottomPanel.add(exportButton);
		bottomPanel.add(closeButton);

		root.add(bottomPanel, BorderLayout.SOUTH);

		generateButton.addActionListener(e -> loadReport());
		monthBox.addActionListener(e -> loadReport());
		exportButton.addActionListener(e -> exportReport());
		closeButton.addActionListener(e -> dispose());

		setContentPane(root);

		loadReport();
	}

	private DefaultTableModel createTableModel(String firstColumn, String secondColumn) {

		return new DefaultTableModel(new String[] { firstColumn, secondColumn }, 0) {

			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
	}

	private void loadReport() {

		YearMonth month = (YearMonth) monthBox.getSelectedItem();

		if (month == null) {
			return;
		}

		categoryModel.setRowCount(0);
		contributionModel.setRowCount(0);

		try {

			totalLabel.setText(String.format("RM%.2f", controller.getMonthlySpending(month)));

			Map<String, BigDecimal> categories = controller.getCategorySpending(month);

			for (Map.Entry<String, BigDecimal> entry : categories.entrySet()) {

				categoryModel.addRow(new Object[] { entry.getKey(), String.format("%.2f", entry.getValue()) });
			}

			Map<String, BigDecimal> contributions = controller.getHousemateContributions(month);

			for (Map.Entry<String, BigDecimal> entry : contributions.entrySet()) {

				contributionModel.addRow(new Object[] { entry.getKey(), String.format("%.2f", entry.getValue()) });
			}

		} catch (ValidationException e) {

			totalLabel.setText("Unavailable");
			categoryModel.setRowCount(0);
			contributionModel.setRowCount(0);

			UiUtil.showError(this, e.getMessage());
		}
	}

	private void exportReport() {

		YearMonth month = (YearMonth) monthBox.getSelectedItem();

		if (month == null) {
			return;
		}

		JFileChooser chooser = new JFileChooser();

		chooser.setDialogTitle("Save Monthly Report");

		chooser.setFileFilter(new FileNameExtensionFilter("PDF Files", "pdf"));

		chooser.setSelectedFile(new File("SplitMate_Report_" + month + ".pdf"));

		if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
			return;
		}

		File file = chooser.getSelectedFile();

		if (!file.getName().toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {

			file = new File(file.getAbsolutePath() + ".pdf");
		}

		try {

			String houseName = AdminDashboardFrame.houseName(Session.getCurrentUser());

			BigDecimal total = controller.getMonthlySpending(month);

			Map<String, BigDecimal> categories = controller.getCategorySpending(month);

			Map<String, BigDecimal> contributions = controller.getHousemateContributions(month);

			PDFExporter.export(file, houseName, month, total, categories, contributions);

			UiUtil.showInfo(this, "PDF exported successfully!");

		} catch (FileAlreadyExistsException e) {

			UiUtil.showError(this, "File already exists. Please choose another filename.");

		} catch (ValidationException | IOException | DocumentException e) {

			UiUtil.showError(this, "Unable to export PDF: " + e.getMessage());
		}
	}
}
