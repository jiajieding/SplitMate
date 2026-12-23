package splitmate.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;
import java.awt.GridLayout;
import javax.swing.*;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.data.general.DefaultPieDataset;

import splitmate.controller.ReportController;
import splitmate.util.ValidationException;

public class AdminSummaryPanel extends JPanel {

	private final ReportController controller = new ReportController();

	private final JComboBox<YearMonth> monthBox = new JComboBox<>();

	private final JLabel totalLabel = new JLabel("RM0.00", JLabel.CENTER);

	private final JLabel outstandingLabel = new JLabel("RM0.00", JLabel.CENTER);

	private final JLabel membersLabel = new JLabel("0", JLabel.CENTER);

	private final DefaultPieDataset<String> dataset = new DefaultPieDataset<>();

	public AdminSummaryPanel() {

		setLayout(new BorderLayout(10, 10));

		JPanel filterPanel = new JPanel(new FlowLayout());

		filterPanel.add(new JLabel("Select Month:"));

		for (int i = 0; i < 12; i++) {
			monthBox.addItem(YearMonth.now().minusMonths(i));
		}

		filterPanel.add(monthBox);

		JButton refreshButton = new JButton("Refresh");
		filterPanel.add(refreshButton);

		add(filterPanel, BorderLayout.NORTH);

		JPanel summaryPanel = new JPanel(new BorderLayout());

		summaryPanel.setBorder(BorderFactory.createTitledBorder("Monthly Total Spending"));

		totalLabel.setFont(new Font("Arial", Font.BOLD, 32));

		summaryPanel.add(totalLabel, BorderLayout.CENTER);

		JFreeChart chart = ChartFactory.createPieChart("Spending by Category", dataset, true, true, false);

		chart.getPlot().setNoDataMessage("No expenses recorded for this month");

		ChartPanel chartPanel = new ChartPanel(chart);

		JPanel contentPanel = new JPanel(new BorderLayout(10, 10));

		JPanel outstandingPanel = new JPanel(new BorderLayout());

		outstandingPanel.setBorder(BorderFactory.createTitledBorder("Outstanding (All Time)"));

		outstandingLabel.setFont(new Font("Arial", Font.BOLD, 26));

		outstandingPanel.add(outstandingLabel, BorderLayout.CENTER);

		JPanel membersPanel = new JPanel(new BorderLayout());

		membersPanel.setBorder(BorderFactory.createTitledBorder("Active Members"));

		membersLabel.setFont(new Font("Arial", Font.BOLD, 26));

		membersPanel.add(membersLabel, BorderLayout.CENTER);

		JPanel cardsPanel = new JPanel(new GridLayout(1, 3, 10, 10));

		cardsPanel.add(summaryPanel);
		cardsPanel.add(outstandingPanel);
		cardsPanel.add(membersPanel);

		contentPanel.add(cardsPanel, BorderLayout.NORTH);
		contentPanel.add(chartPanel, BorderLayout.CENTER);

		add(contentPanel, BorderLayout.CENTER);

		monthBox.addActionListener(e -> loadSummary());
		refreshButton.addActionListener(e -> loadSummary());

		loadSummary();
	}

	private void loadSummary() {

		YearMonth month = (YearMonth) monthBox.getSelectedItem();

		if (month == null) {
			return;
		}

		try {
			totalLabel.setText(String.format("RM%.2f", controller.getMonthlySpending(month)));

			outstandingLabel.setText(String.format("RM%.2f", controller.getTotalOutstanding()));

			membersLabel.setText(String.valueOf(controller.getActiveMemberCount()));

			Map<String, BigDecimal> categories = controller.getCategorySpending(month);

			dataset.clear();

			for (Map.Entry<String, BigDecimal> entry : categories.entrySet()) {

				dataset.setValue(entry.getKey(), entry.getValue());
			}

		} catch (ValidationException e) {

			totalLabel.setText("Unavailable");
			outstandingLabel.setText("Unavailable");
			membersLabel.setText("Unavailable");
			dataset.clear();

			UiUtil.showError(this, e.getMessage());
		}
	}
}