lab7 - social network, JavaFX GUI (MAP 2026-2027)
continua lab6 (peste repository-urile JDBC paginate): UI-ul consola e inlocuit cu o
interfata grafica JavaFX; restul proiectului (domain, repository, validators) ramane
neschimbat. repository.type trebuie sa fie DATABASE (singura persistenta care are
cereri de prietenie).

how to run
- baza de date: data/schema.sql, rulat o singura data in pgAdmin (adauga si tabela
  noua friend_requests fata de lab6).
- copiaza src/main/resources/config.example.properties -> config.properties si pune
  parola reala la db.password (config.properties e in .gitignore).
- File -> Open -> folderul lab7 (IntelliJ il recunoaste ca proiect Gradle, cu plugin-ul
  JavaFX deja configurat in build.gradle.kts).
- run gui.StartApplication (sau ./gradlew run).

1. arhitectura (MVC + Observer)
- StartApplication (Application): in init() construieste repository-urile prin
  RepositoryFactory si NetworkService; in start() incarca fxml/main.fxml si da
  service-ul controllerului prin setter (MainController.setService).
- NetworkService extends util.observer.AbstractObservable: orice metoda care schimba
  date (addUser, updateUser, removeUser, addFriendship, removeFriendship,
  sendFriendRequest, respondToFriendRequest) cheama notifyObservers() la final.
- MainController implements util.observer.Observer: update() reincarca ObservableList-
  urile (userii paginati, combo-ul de utilizatori, prietenii paginati ai userului
  selectat, cererile primite) din service, fara sa stie nimic despre SQL.
- EditUserController e fereastra separata de adaugare/editare (fxml/edit-user.fxml);
  primeste userul selectat prin setUser(user), null la adaugare, ca
  EditMessageTaskController din arhitectura de seminar.

2. cereri de prietenie
- domain.CererePrietenie(id, from, to, status, date) + enum domain.StatusCerere
  (PENDING/APPROVED/REJECTED); tabela friend_requests(id, from_id, to_id, status, date),
  id generat, from_id/to_id FK catre users(id) ON DELETE CASCADE.
- repository.db.CererePrietenieDbRepository implementeaza Repository<Long,
  CererePrietenie> (JDBC, acelasi stil cu UserDbRepository/FriendshipDbRepository).
- regulile sunt in NetworkService: sendFriendRequest arunca ValidationException daca
  from == to, daca cei doi sunt deja prieteni, sau daca exista deja o cerere PENDING
  intre ei (in orice sens); respondToFriendRequest verifica ca raspunde chiar
  destinatarul (responderId == request.getTo()) si ca cererea e inca PENDING, apoi
  seteaza APPROVED/REJECTED; la APPROVED adauga si prietenia.
- in GUI: userul selectat in tabel e "userul curent" caruia i se arata prietenii
  (paginat) si cererile primite (panoul din dreapta, cu Accept/Reject pe fiecare
  cerere); trimiterea unei cereri se face alegand un alt user din combo si apasand
  "Send request".

3. tratarea exceptiilor
- ValidationException, RepositoryException, IllegalArgumentException (si
  EntityNotFoundException/DuplicateEntityException, subclase de SocialNetworkException)
  sunt prinse in controllere si afisate cu gui.MessageAlert.show(e.getMessage()) -
  fara stack trace, fara catch gol, fara catch (Exception e).

4. demonstratie (pgAdmin + GUI)
- o cerere aprobata: apare in lista de prieteni a ambilor useri dupa accept.
- o cerere respinsa: statusul devine REJECTED, nu se creeaza prietenie.
- o cerere duplicata: a doua incercare de a trimite o cerere catre acelasi user (cat
  timp prima e PENDING) e refuzata cu mesaj in MessageAlert.
- statusurile (PENDING/APPROVED/REJECTED) se pot verifica direct in friend_requests
  din pgAdmin.
