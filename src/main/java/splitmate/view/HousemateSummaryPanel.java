package splitmate.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Map;

import javax.swing.*;
import java.awt.Dimension;
import javax.swing.table.DefaultTableModel;
import splitmate.model.ReportExpense;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.data.general.DefaultPieDataset;

import splitmate.controller.ReportController;
import splitmate.util.ValidationException;

public class HousemateSummaryPanel extends JPanel {

	private final ReportController controller = new ReportController();

	private final JComboBox<YearMonth> monthBox = new JComboBox<>();

	private final JLabel balanceLabel = new JLabel("RM0.00", JLabel.CENTER);

	private final JLabel spendingLabel = new JLabel("RM0.00", JLabel.CENTER);

	private final DefaultPieDataset<String> dataset = new DefaultPieDataset<>();

	private final DefaultTableModel expenseModel = new DefaultTableModel(
			new String[] { "Date", "Description", "Category", "Amount" }, 0) {

		@Override
		public boolean isCellEditable(int row, int column) {
			return false;
		}
	};

	public HousemateSummaryPanel() {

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

		JPanel balancePanel = new JPanel(new BorderLayout());

		balancePanel.setBorder(BorderFactory.createTitledBorder("Personal Balance (All Time)"));

		balanceLabel.setFont(new Font("Arial", Font.BOLD, 24));

		balancePanel.add(balanceLabel, BorderLayout.CENTER);

		JPanel spendingPanel = new JPanel(new BorderLayout());

		spendingPanel.setBorder(BorderFactory.createTitledBorder("Monthly Household Spending"));

		spendingLabel.setFont(new Font("Arial", Font.BOLD, 24));

		spendingPanel.add(spendingLabel, BorderLayout.CENTER);

		JPanel cardsPanel = new JPanel(new GridLayout(1, 2, 10, 10));

		cardsPanel.add(balancePanel);
		cardsPanel.add(spendingPanel);

		JFreeChart chart = ChartFactory.createPieChart("Household Spending by Category", dataset, true, true, false);

		chart.getPlot().setNoDataMessage("No expenses recorded for this month");

		JPanel contentPanel = new JPanel(new BorderLayout(10, 10));

		contentPanel.add(cardsPanel, BorderLayout.NORTH);
		contentPanel.add(new ChartPanel(chart), BorderLayout.CENTER);
		JTable expenseTable = new JTable(expenseModel);

		expenseTable.setRowHeight(24);
		expenseTable.setFillsViewportHeight(true);

		JScrollPane expenseScroll = new JScrollPane(expenseTable);

		expenseScroll.setPreferredSize(new Dimension(0, 140));

		expenseScroll.setBorder(BorderFactory.createTitledBorder("Recent Expenses"));

		contentPanel.add(expenseScroll, BorderLayout.SOUTH);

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
			BigDecimal balance = controller.getPersonalBalance();

			if (balance.signum() < 0) {

				balanceLabel.setText(String.format("You owe RM%.2f", balance.abs()));

			} else if (balance.signum() > 0) {

				balanceLabel.setText(String.format("Owed to you RM%.2f", balance));

			} else {

				balanceLabel.setText("Fully Settled");
			}

			spendingLabel.setText(String.format("RM%.2f", controller.getMonthlySpending(month)));

			Map<String, BigDecimal> categories = controller.getCategorySpending(month);

			dataset.clear();

			for (Map.Entry<String, BigDecimal> entry : categories.entrySet()) {

				dataset.setValue(entry.getKey(), entry.getValue());
			}

			expenseModel.setRowCount(0);

			for (ReportExpense expense : controller.getRecentExpenses(month)) {

				expenseModel.addRow(new Object[] { expense.expenseDate(), expense.description(), expense.category(),
						String.format("RM%.2f", expense.amount()) });
			}

		} catch (ValidationException e) {

			balanceLabel.setText("Unavailable");
			spendingLabel.setText("Unavailable");
			dataset.clear();
			expenseModel.setRowCount(0);

			UiUtil.showError(this, e.getMessage());
		}
	}
}