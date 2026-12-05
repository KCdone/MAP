package repository;

import domain.Entity;
import util.paging.Page;
import util.paging.Pageable;

/**
 * A repository that can also return its entities one page at a time.
 *
 * @param <ID> the type of the id of the entities
 * @param <E>  the type of the entities saved in the repository
 */
public interface PagingRepository<ID, E extends Entity<ID>> extends Repository<ID, E> {

    /**
     * @param pageable the requested page (page number and page size)
     * @return the requested page of entities, ordered by id; a page number past the
     * last page returns an empty page
     * @throws IllegalArgumentException if pageable has a negative page number or a page size <= 0
     */
    Page<E> findAllOnPage(Pageable pageable);
}
