package util.paging;

/**
 * Describes which page of a paged list is requested: the page number (0-based)
 * and the number of elements per page.
 */
public class Pageable {
    private final int pageNumber;
    private final int pageSize;

    /**
     * @param pageNumber the page number, starting at 0
     * @param pageSize   the number of elements per page
     * @throws IllegalArgumentException if pageNumber is negative or pageSize is not positive
     */
    public Pageable(int pageNumber, int pageSize) {
        if (pageNumber < 0) {
            throw new IllegalArgumentException("pageNumber must not be negative.");
        }
        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be positive.");
        }
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    /**
     * @return the page number, starting at 0
     */
    public int getPageNumber() {
        return pageNumber;
    }

    /**
     * @return the number of elements per page
     */
    public int getPageSize() {
        return pageSize;
    }

    /**
     * @return the number of elements to skip to reach this page (pageNumber * pageSize)
     */
    public int getOffset() {
        return pageNumber * pageSize;
    }
}
