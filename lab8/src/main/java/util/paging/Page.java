package util.paging;

import java.util.List;

/**
 * One page of a paged list: the elements on this page, and the total number of elements
 * in the whole (unpaged) list, needed to compute how many pages there are.
 *
 * @param <E> the type of the elements
 */
public class Page<E> {
    private final List<E> elementsOnPage;
    private final long totalNumberOfElements;

    /**
     * @param elementsOnPage        the elements on this page
     * @param totalNumberOfElements the total number of elements in the whole list
     */
    public Page(List<E> elementsOnPage, long totalNumberOfElements) {
        this.elementsOnPage = elementsOnPage;
        this.totalNumberOfElements = totalNumberOfElements;
    }

    /**
     * @return the elements on this page
     */
    public List<E> getElementsOnPage() {
        return elementsOnPage;
    }

    /**
     * @return the total number of elements in the whole (unpaged) list
     */
    public long getTotalNumberOfElements() {
        return totalNumberOfElements;
    }
}
