package kidscheckin.model;

import java.util.ArrayList;
import java.util.List;

/** Read-only tabular result for reports and history screens. */
public class ReportTable {
    private final String[] columns;
    private final List<Object[]> rows = new ArrayList<>();

    public ReportTable(String... columns) {
        this.columns = columns;
    }

    public void addRow(Object... values) {
        rows.add(values);
    }

    public String[] getColumns() { return columns; }
    public List<Object[]> getRows() { return rows; }
    public boolean isEmpty() { return rows.isEmpty(); }
}
