import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.file.*;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

public class BudgetWise extends JFrame {

    private final String CSV_FILE = "budget_data.csv";
    private final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private JTable table;
    private DefaultTableModel model;
    private JComboBox<String> categoryBox, typeBox, currencyBox, filterCatBox;
    private JLabel balanceLabel, incomeLabel, expenseLabel, goalLabel, goalProgressLabel;
    private JTextField descField, amountField, goalField;
    private JSpinner dateSpinner;
    private List<Transaction> transactions = new ArrayList<>();
    private Set<String> categories = new LinkedHashSet<>(Arrays.asList(
            "Food", "Rent", "Transport", "Entertainment", "Health", "Bills", "Savings"));
    private String currency = "$";
    private double incomeGoal = 0;

    public BudgetWise() {
        setTitle("BudgetWise");
        setSize(900, 600);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(new Color(30, 30, 30));
        setLayout(new BorderLayout());

        loadData();
        add(buildTabs(), BorderLayout.CENTER);
        refreshSummary();
        setVisible(true);
    }

    private JTabbedPane buildTabs() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.setBackground(new Color(45, 45, 45));
        tabs.setForeground(Color.WHITE);
        tabs.addTab("Dashboard", buildDashboard());
        tabs.addTab("Transactions", buildTransactions());
        tabs.addTab("Categories", buildCategories());
        tabs.addTab("Settings", buildSettings());
        return tabs;
    }

    private JPanel buildDashboard() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(30, 30, 30));

        JPanel summary = new JPanel(new GridLayout(1, 3));
        summary.setBackground(new Color(30, 30, 30));
        incomeLabel = labelBox("Income: " + currency + "0.00", new Color(76, 175, 80));
        expenseLabel = labelBox("Expenses: " + currency + "0.00", new Color(244, 67, 54));
        balanceLabel = labelBox("Balance: " + currency + "0.00", new Color(33, 150, 243));
        summary.add(incomeLabel);
        summary.add(expenseLabel);
        summary.add(balanceLabel);

        JPanel center = new JPanel(new GridLayout(1, 2));
        center.setBackground(new Color(30, 30, 30));
        center.add(new PieChartPanel());
        center.add(new BarChartPanel());

        p.add(summary, BorderLayout.NORTH);
        p.add(center, BorderLayout.CENTER);
        return p;
    }

    private JLabel labelBox(String text, Color color) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setForeground(color);
        l.setFont(new Font("Arial", Font.BOLD, 16));
        l.setBorder(new EmptyBorder(10, 10, 10, 10));
        return l;
    }

    private JPanel buildTransactions() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(new Color(30, 30, 30));

        model = new DefaultTableModel(new Object[] { "Date", "Description", "Category", "Type", "Amount" }, 0);
        table = new JTable(model);
        table.setBackground(new Color(45, 45, 45));
        table.setForeground(Color.WHITE);
        table.setFillsViewportHeight(true);
        refreshTable();

        JScrollPane scroll = new JScrollPane(table);
        panel.add(scroll, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridLayout(2, 6, 5, 5));
        form.setBackground(new Color(30, 30, 30));
        descField = new JTextField();
        amountField = new JTextField();
        dateSpinner = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor ed = new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd");
        dateSpinner.setEditor(ed);
        categoryBox = new JComboBox<>(categories.toArray(new String[0]));
        typeBox = new JComboBox<>(new String[] { "Income", "Expense" });
        JButton addBtn = new JButton("Add");
        JButton delBtn = new JButton("Delete");
        styleBtn(addBtn);
        styleBtn(delBtn);

        addBtn.addActionListener(e -> addTransaction());
        delBtn.addActionListener(e -> deleteTransaction());

        form.add(new JLabel("Description", SwingConstants.CENTER));
        form.add(new JLabel("Amount", SwingConstants.CENTER));
        form.add(new JLabel("Date", SwingConstants.CENTER));
        form.add(new JLabel("Category", SwingConstants.CENTER));
        form.add(new JLabel("Type", SwingConstants.CENTER));
        form.add(new JLabel(""));
        form.add(descField);
        form.add(amountField);
        form.add(dateSpinner);
        form.add(categoryBox);
        form.add(typeBox);
        form.add(addBtn);

        JPanel bottom = new JPanel();
        bottom.setBackground(new Color(30, 30, 30));
        bottom.add(delBtn);

        panel.add(form, BorderLayout.NORTH);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildCategories() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(new Color(30, 30, 30));

        DefaultListModel<String> catModel = new DefaultListModel<>();
        categories.forEach(catModel::addElement);
        JList<String> list = new JList<>(catModel);
        list.setBackground(new Color(45, 45, 45));
        list.setForeground(Color.WHITE);

        JTextField newCat = new JTextField();
        JButton addCat = new JButton("Add");
        JButton delCat = new JButton("Remove");
        styleBtn(addCat);
        styleBtn(delCat);

        addCat.addActionListener(e -> {
            String c = newCat.getText().trim();
            if (!c.isEmpty() && !categories.contains(c)) {
                categories.add(c);
                catModel.addElement(c);
                categoryBox.addItem(c);
                newCat.setText("");
            }
        });
        delCat.addActionListener(e -> {
            String sel = list.getSelectedValue();
            if (sel != null) {
                categories.remove(sel);
                catModel.removeElement(sel);
                categoryBox.removeItem(sel);
            }
        });

        JPanel top = new JPanel(new GridLayout(1, 3, 5, 5));
        top.setBackground(new Color(30, 30, 30));
        top.add(newCat);
        top.add(addCat);
        top.add(delCat);

        p.add(top, BorderLayout.NORTH);
        p.add(new JScrollPane(list), BorderLayout.CENTER);
        return p;
    }

    private JPanel buildSettings() {
        JPanel p = new JPanel(new GridLayout(4, 2, 10, 10));
        p.setBackground(new Color(30, 30, 30));
        p.setBorder(new EmptyBorder(40, 80, 40, 80));

        goalField = new JTextField();
        JButton goalBtn = new JButton("Set Goal");
        styleBtn(goalBtn);
        goalLabel = new JLabel("Monthly Goal: " + currency + incomeGoal, SwingConstants.CENTER);
        goalLabel.setForeground(Color.WHITE);
        goalProgressLabel = new JLabel("Progress: 0%", SwingConstants.CENTER);
        goalProgressLabel.setForeground(Color.GRAY);

        goalBtn.addActionListener(e -> {
            try {
                incomeGoal = Double.parseDouble(goalField.getText());
                goalLabel.setText("Monthly Goal: " + currency + incomeGoal);
                saveData();
                refreshSummary();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Invalid goal.");
            }
        });

        currencyBox = new JComboBox<>(new String[] { "$", "€", "₹", "£", "¥" });
        currencyBox.setSelectedItem(currency);
        currencyBox.addActionListener(e -> {
            currency = (String) currencyBox.getSelectedItem();
            refreshSummary();
        });

        p.add(new JLabel("Set Income Goal:", SwingConstants.RIGHT));
        p.add(goalField);
        p.add(new JLabel(""));
        p.add(goalBtn);
        p.add(new JLabel("Currency:", SwingConstants.RIGHT));
        p.add(currencyBox);
        p.add(goalLabel);
        p.add(goalProgressLabel);
        return p;
    }

    private void styleBtn(JButton b) {
        b.setBackground(new Color(76, 175, 80));
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
    }

    private void addTransaction() {
        try {
            String desc = descField.getText().trim();
            double amt = Double.parseDouble(amountField.getText());
            LocalDate date = LocalDate
                    .parse(new java.text.SimpleDateFormat("yyyy-MM-dd").format(((Date) dateSpinner.getValue())));
            String cat = (String) categoryBox.getSelectedItem();
            String type = (String) typeBox.getSelectedItem();
            if (desc.isEmpty())
                return;
            transactions.add(new Transaction(date, desc, cat, type, amt));
            descField.setText("");
            amountField.setText("");
            refreshTable();
            saveData();
            refreshSummary();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid entry.");
        }
    }

    private void deleteTransaction() {
        int row = table.getSelectedRow();
        if (row >= 0) {
            transactions.remove(row);
            refreshTable();
            saveData();
            refreshSummary();
        }
    }

    private void refreshTable() {
        model.setRowCount(0);
        for (Transaction t : transactions)
            model.addRow(new Object[] { t.date.toString(), t.desc, t.category, t.type,
                    currency + String.format("%.2f", t.amount) });
    }

    private void refreshSummary() {
        double inc = 0, exp = 0;
        for (Transaction t : transactions) {
            if (t.type.equals("Income"))
                inc += t.amount;
            else
                exp += t.amount;
        }
        double bal = inc - exp;
        incomeLabel.setText("Income: " + currency + String.format("%.2f", inc));
        expenseLabel.setText("Expenses: " + currency + String.format("%.2f", exp));
        balanceLabel.setText("Balance: " + currency + String.format("%.2f", bal));
        if (incomeGoal > 0) {
            double pct = Math.min(100, (bal / incomeGoal) * 100);
            goalProgressLabel.setText("Progress: " + String.format("%.0f%%", pct));
        }
        repaint();
    }

    private void loadData() {
        try {
            if (!Files.exists(Paths.get(CSV_FILE)))
                return;
            List<String> lines = Files.readAllLines(Paths.get(CSV_FILE));
            for (String l : lines) {
                String[] p = l.split(",");
                if (p.length == 5) {
                    transactions
                            .add(new Transaction(LocalDate.parse(p[0]), p[1], p[2], p[3], Double.parseDouble(p[4])));
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void saveData() {
        try (PrintWriter pw = new PrintWriter(new FileWriter(CSV_FILE))) {
            for (Transaction t : transactions)
                pw.println(t.date + "," + t.desc + "," + t.category + "," + t.type + "," + t.amount);
        } catch (Exception ignored) {
        }
    }

    class Transaction {
        LocalDate date;
        String desc;
        String category;
        String type;
        double amount;

        Transaction(LocalDate d, String de, String c, String t, double a) {
            date = d;
            desc = de;
            category = c;
            type = t;
            amount = a;
        }
    }

    // --- Pie chart panel (category share) ---
    class PieChartPanel extends JPanel {
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            setBackground(new Color(30, 30, 30));
            Graphics2D g2 = (Graphics2D) g;
            Map<String, Double> sums = new LinkedHashMap<>();
            for (Transaction t : transactions)
                if (t.type.equals("Expense"))
                    sums.merge(t.category, t.amount, Double::sum);

            double total = sums.values().stream().mapToDouble(Double::doubleValue).sum();
            if (total <= 0)
                return;

            int size = Math.min(getWidth(), getHeight()) - 50;
            int x = (getWidth() - size) / 2, y = (getHeight() - size) / 2;
            int start = 0;
            Random rnd = new Random(0);

            for (Map.Entry<String, Double> e : sums.entrySet()) {
                int angle = (int) Math.round((e.getValue() / total) * 360);
                g2.setColor(new Color(Color.HSBtoRGB(rnd.nextFloat(), 0.6f, 1f)));
                g2.fillArc(x, y, size, size, start, angle);
                start += angle;
            }

            g2.setColor(Color.WHITE);
            g2.drawString("Expense Breakdown", 10, 20);
        }
    }

    // --- Bar chart panel (income vs. expense) ---
    class BarChartPanel extends JPanel {
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            setBackground(new Color(30, 30, 30));
            Graphics2D g2 = (Graphics2D) g;

            double inc = 0, exp = 0;
            for (Transaction t : transactions) {
                if (t.type.equals("Income"))
                    inc += t.amount;
                else
                    exp += t.amount;
            }
            double max = Math.max(inc, exp);
            int w = getWidth() / 3, h = getHeight() - 80;

            int incH = (int) (h * (inc / max));
            int expH = (int) (h * (exp / max));

            int base = getHeight() - 40;
            g2.setColor(new Color(76, 175, 80));
            g2.fillRect(w, base - incH, 80, incH);
            g2.setColor(new Color(244, 67, 54));
            g2.fillRect(2 * w, base - expH, 80, expH);

            g2.setColor(Color.WHITE);
            g2.drawString("Income", w + 20, base + 15);
            g2.drawString("Expense", 2 * w + 10, base + 15);
            g2.drawString("Income vs Expense", 10, 20);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(BudgetWise::new);

    }
}