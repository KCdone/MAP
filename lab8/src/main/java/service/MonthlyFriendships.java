package service;

import java.time.YearMonth;

/**
 * The number of friendships created in a given month (R4).
 *
 * @param month the month
 * @param count how many friendships were created in this month
 */
public record MonthlyFriendships(YearMonth month, long count) {
}
