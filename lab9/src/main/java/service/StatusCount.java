package service;

import domain.StatusCerere;

/**
 * The number of friend requests with a given status (R4).
 *
 * @param status the status of the requests
 * @param count  how many requests have this status
 */
public record StatusCount(StatusCerere status, long count) {
}
