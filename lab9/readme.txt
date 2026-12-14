lab9 - social network, login, chat, observer tipizat, trimitere asincrona (MAP 2026-2027)
continua lab8: aceeasi baza de date (socialnetwork), plus coloana users.password si
tabelele noi messages / message_recipients (data/schema.sql din acest folder).
repository.type trebuie sa fie DATABASE (mesajele si cererile nu exista in MEMORY/FILE).

how to run
- ruleaza o singura data data/schema.sql (dupa schema lab8) in pgAdmin, pe baza
  socialnetwork; adauga coloana password si creeaza messages/message_recipients.
  Userii existenti primesc parola "parola" (hash SHA-256), ca sa se poata loga direct.
- copiaza src/main/resources/config.example.properties -> config.properties si pune
  parola reala la db.password (config.properties e in .gitignore).
- File -> Open -> folderul lab9 (proiect Gradle, plugin JavaFX configurat).
- run gui.StartApplication (sau ./gradlew run); rulare teste: ./gradlew test.
- login: orice username din tabela users (ex. ana.pop), parola "parola".

1. autentificare
   - fereastra de login (fxml/login.fxml, gui.LoginController) ramane deschisa dupa un
     login reusit, ca sa se poata loga pe rand mai multi utilizatori (fiecare intr-o
     fereastra separata, gui.UserWindowController).
   - verificarea username+parola e in service.AuthService.login(...), nu in controller;
     parola e comparata ca hash SHA-256 (MessageDigest), niciodata in clar; mesajul de
     eroare e acelasi pentru username gresit sau parola gresita.
   - fereastra userului arata numele lui in titlul ferestrei (Stage.setTitle), prietenii
     paginat (NetworkService.getFriendsOnPage, findFriendsOnPage din lab6) si cererile
     primite.

2. domain.Message si reguli (service.MessageService)
   - Message(id, fromId, toIds: List<Long>, text, date, replyTo), replyTo null la un
     mesaj nou. Tabelele messages(id, from_id, text, date, reply_to) si
     message_recipients(message_id, to_id), cu chei straine (repository.db.MessageDbRepository).
   - conversatia dintre doi utilizatori: findConversation(userId1, userId2), un singur
     SELECT (join pe message_recipients), ordonat dupa data.
   - reguli in MessageService.sendMessage: cel putin un destinatar, fiecare destinatar
     trebuie sa fie prieten cu expeditorul, textul nu poate fi gol, iar un reply e permis
     doar daca expeditorul a fost printre destinatarii mesajului la care raspunde
     (MessageDbRepository.isRecipient).

3. Observer tipizat (util.observer.Observer<E> / AbstractObservable<E>)
   - evenimente in service.event: MessageEvent, FriendRequestEvent, FriendshipEvent
     (toate implementeaza NetworkEvent); NetworkService si MessageService publica fiecare
     tipul lui de eveniment in loc de un update() generic fara parametri.
   - UserWindowController se inregistreaza pe ambele servicii si filtreaza: un mesaj nou
     se adauga direct in ObservableList (fara recitirea conversatiei) doar daca priveste
     conversatia deschisa in fereastra respectiva si nu a fost deja afisat de expeditor;
     o prietenie noua reincarca doar pagina curenta de prieteni (loadFriendsPage), nu tot
     restul ferestrei.
   - fiecare fereastra apeleaza removeObserver pe ambele servicii in setOnCloseRequest
     (LoginController.openUserWindow -> UserWindowController.onWindowClosing).

4. executie asincrona (gui.UserWindowController.sendAsync)
   - trimiterea unui mesaj: CompletableFuture.supplyAsync(() -> { Thread.sleep(3000);
     return messageService.sendMessage(...); }, executor), executorul fiind un singur
     ExecutorService creat in StartApplication.init() si trecut prin gui.AppContext.
   - rezultatul se trateaza in thenAccept (fara get()/join()): mesajul apare imediat la
     expeditor ca "sending...", apoi e inlocuit cu textul si ora reale cand se termina
     trimiterea; o eroare (reguli incalcate sau baza de date oprita) e prinsa cu
     exceptionally si afisata cu gui.MessageAlert, iar randul din chat arata "(not sent)".
   - notifyObservers() din services ruleaza pe thread-ul de fond al CompletableFuture;
     orice reactie a unei ferestre (update() din UserWindowController) trece prin
     Platform.runLater inainte sa atinga scena JavaFX.
   - StartApplication.stop() apeleaza executor.shutdown().

5. GUI chat (fxml/user-window.fxml)
   - ListView<User> cu CellFactory pentru prieteni (arata doar username-ul); selectarea
     unui singur prieten deschide conversatia cu el, selectarea mai multora pregateste un
     mesaj trimis catre toti cei selectati (fara fereastra de conversatie, pentru ca nu
     exista o singura conversatie de aratat).
   - chatListView arata [ora] expeditor: text, cu "(Re: ...)" inaintea textului cand
     mesajul e raspuns la altul; "Reply to selected" / "Cancel reply" controleaza la ce
     mesaj raspunde urmatorul trimis.
   - butonul "Reports" deschide fereastra de rapoarte R1-R4 din lab8 (neschimbata) pentru
     userul logat.

demonstratie (ceruta in enunt)
   - porneste aplicatia, logheaza-te ca ana.pop / parola (fereastra de login ramane
     deschisa); incearca si o parola gresita -> acelasi mesaj de eroare.
   - in alta fereastra de login (acelasi proces), logheaza-te cu alt user, de exemplu
     ion.ionescu / parola.
   - din fereastra lui ana, trimite o cerere de prietenie catre ion (daca nu sunt deja
     prieteni); in fereastra lui ion apare imediat in "New requests (1)".
   - ion accepta cererea; fereastra lui ana isi reincarca pagina de prieteni cu ion in ea,
     fara sa fi fost nevoie de nicio actiune manuala.
   - ana selecteaza acum pe ion in lista de prieteni si ii scrie un mesaj: mesajul apare
     instant la ana ca "sending...", interfata ramane utilizabila (poate schimba pagina
     de prieteni in timp ce asteapta), dupa 3 secunde apare ora trimiterii; la ion mesajul
     apare live in fereastra lui (daca are conversatia cu ana deschisa).
   - ion inchide fereastra lui; ana ii mai scrie un mesaj - trimiterea se termina normal,
     fara nicio eroare (fereastra inchisa nu mai primeste evenimente, pentru ca s-a
     apelat removeObserver).
