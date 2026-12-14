package gui;

import service.AuthService;
import service.MessageService;
import service.NetworkService;
import service.RaportService;

import java.util.concurrent.ExecutorService;

/**
 * Bundles the services and the shared executor, so each window only needs one setter
 * instead of one per collaborator.
 *
 * @param authService    checks a login attempt
 * @param networkService users, friendships and friend requests
 * @param messageService sending messages and reading a conversation
 * @param raportService  the R1-R4 reports (lab 8)
 * @param executor       the single thread pool used for every asynchronous send
 */
public record AppContext(AuthService authService, NetworkService networkService, MessageService messageService,
                          RaportService raportService, ExecutorService executor) {
}
