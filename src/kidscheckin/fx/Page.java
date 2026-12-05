package kidscheckin.fx;

/** A screen shown in the main content area when its sidebar item is selected. */
interface Page {

    String getTitle();

    String getSubtitle();

    /** Reloads data from the database. Called every time the page is shown. */
    default void refresh() {
    }
}
