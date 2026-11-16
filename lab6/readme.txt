lab6 - social network (MAP 2026-2027)
continua lab5: aceeasi aplicatie, dar lista de utilizatori si lista de prieteni ai unui
utilizator se pot afisa paginat (doar pentru repository.type=DATABASE).

how to run
- baza de date: aceeasi ca la lab5 (data/schema.sql, rulat o singura data in pgAdmin).
- copiaza src/main/resources/config.example.properties -> config.properties si pune
  parola reala la db.password (config.properties e in .gitignore, nu se urca pe git).
  page.size controleaza numarul de elemente pe pagina.
- File -> Open -> folderul lab6 (IntelliJ il recunoaste ca proiect Gradle)
- run Main; optiunile 10 si 11 din meniu arata paginat userii, respectiv prietenii
  unui user (navigare cu n / p / q).

1. util.paging (2p)
- Pageable(pageNumber, pageSize): valideaza in constructor (pageNumber < 0 sau
  pageSize <= 0 -> IllegalArgumentException), asa ca regula e aplicata o singura data,
  indiferent daca Pageable e construit din service sau direct din UI.
- Page<E>(elementsOnPage, totalNumberOfElements): clasa de date simpla; numarul de
  pagini se calculeaza la afisare (ceil(total / pageSize)), nu e stocat in Page.
- PagingRepository<ID, E> extends Repository<ID, E> cu findAllOnPage(Pageable).

2. repository-urile DB
- UserDbRepository implementeaza PagingRepository: SELECT ... ORDER BY id LIMIT ? OFFSET ?
  pentru pagina, si count(*) FROM users pentru total; ambele pe aceeasi conexiune
  (o conexiune noua per apel al findAllOnPage, ca la restul metodelor din lab5).
- FriendshipDbRepository.findFriendsOnPage(userId, pageable) nu e in interfata
  PagingRepository (returneaza Page<User>, nu Page<Friendship>): un singur SELECT cu
  JOIN users si WHERE id1 = ? OR id2 = ?, paginat cu LIMIT/OFFSET in SQL. Pe fiecare rand
  de friendship, prietenul userului cautat e ales cu un CASE (id1 sau id2, oricare nu e
  userId), deci lista de prieteni nu se filtreaza/sare in Java - totul e in interogare.

3. service si UI
- NetworkService.getUsersOnPage / getFriendsOnPage verifica la runtime daca repository-ul
  e un PagingRepository / FriendshipDbRepository (instanceof); pentru MEMORY/FILE
  (care nu implementeaza paginare) arunca UnsupportedOperationException, prinsa deja de
  ConsoleUI.run() (neschimbat din lab5) - optiunile 10/11 raman afisate in meniu, dar
  spun clar ca functia nu e disponibila pentru persistenta curenta.
- ConsoleUI nu contine SQL; stie doar sa ceara un Pageable si sa arate elementsOnPage /
  totalNumberOfElements din Page.
- o pagina dupa ultima nu e eroare: LIMIT/OFFSET cu offset mai mare decat numarul de
  randuri intoarce pur si simplu un ResultSet gol, deci Page.elementsOnPage() e o lista
  goala.

4. demonstratie
- navigare inainte/inapoi (n/p) pe lista de useri;
- adaugare/stergere de user schimba count(*) imediat, deci "Page x of y" se actualizeaza
  la urmatoarea afisare fara nicio cache in service;
- un user fara prieteni: findFriendsOnPage intoarce o pagina goala ("(no entries)"),
  nu o eroare.
