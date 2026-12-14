lab8 - social network, rapoarte (MAP 2026-2027)
continua lab7 (GUI JavaFX, MVC + Observer, cereri de prietenie): nu se adauga tabele
noi, rapoartele folosesc datele existente (users, friendships, friend_requests).
repository.type trebuie sa fie DATABASE.

how to run
- aceeasi baza de date ca la lab7 (data/schema.sql e identic, fara modificari).
- copiaza src/main/resources/config.example.properties -> config.properties si pune
  parola reala la db.password (config.properties e in .gitignore).
- File -> Open -> folderul lab8 (proiect Gradle, plugin JavaFX configurat).
- run gui.StartApplication (sau ./gradlew run); rulare teste: ./gradlew test.

1. RaportService - serviciu separat (service/RaportService.java), creat in
   StartApplication.init() ca si NetworkService, peste aceleasi 3 repository-uri
   (userRepo, friendshipRepo, friendRequestRepo). Nu modifica date, doar citeste.
   Rezultatele sunt record-uri (HistoryEntry, UserFriendCount, FriendSuggestion,
   StatusCount, MonthlyFriendships), niciodata Map trimis direct in GUI.

2. rapoarte (stream-uri, fara bucle, rezultatele cu collect)
   - R1 history(userId, from, to): concateneaza prieteniile create si cererile
     trimise/primite de user in perioada data, sortate cronologic (Stream.concat +
     sorted + collect).
   - R2 topUsersByFriendCount(n): grupeaza prieteniile o singura data cu groupingBy
     intr-un Map<Long, Set<Long>> (utilizator -> prieteni, metoda friendsByUser()),
     apoi sorteaza userii dupa numarul de prieteni (desc), la egalitate dupa username.
   - R3 friendSuggestions(userId): foloseste acelasi Map<Long, Set<Long>>, ia prietenii
     prietenilor care nu sunt deja prieteni cu userul, numara aparitiile cu
     groupingBy(Function.identity(), counting()) si sorteaza descrescator dupa numarul
     de prieteni comuni.
   - R4 requestCountsByStatus() / friendshipsByMonth(): groupingBy dupa status, resp.
     dupa YearMonth.from(date), cu counting().

3. teste JUnit + Mockito (src/test/java/service/CererePrietenieServiceTest.java)
   - logica cererilor de prietenie a fost scoasa din NetworkService intr-o clasa
     separata, service/CererePrietenieService, ca sa poata fi testata izolat (depinde
     doar de Repository, mockuit cu @Mock, fara baza de date); NetworkService ramane
     observable-ul folosit de GUI si doar delega catre acest service, apoi cheama
     notifyObservers().
   - 4 teste: cerere catre sine -> assertThrows; cerere duplicata PENDING intre
     aceiasi doi utilizatori -> assertThrows; acceptare -> status APPROVED si
     verify(friendshipRepo).save(...); respingere -> status REJECTED si
     verify(friendshipRepo, never()).save(...).
   - ruleaza cu ./gradlew test (mockito-junit-jupiter adaugat in build.gradle.kts).

4. GUI (fereastra Rapoarte)
   - buton nou "Reports" langa Add/Edit/Delete in main.fxml; deschide fxml/reports.fxml
     (gui.ReportsController) pentru userul selectat in tabel.
   - TabPane cu 4 tab-uri, cate unul per raport: R1 are 2 DatePicker + buton Generate +
     ListView; R2 are un Spinner pentru N + buton + ListView; R3 are doar un buton +
     ListView; R4 are un buton + PieChart (status-uri) + BarChart (prietenii pe luni).
   - perioada invalida (lipseste o data) sau raport gol -> gui.MessageAlert.show(...),
     niciodata exceptie needeprinsa; exceptiile din RaportService (SocialNetworkException)
     sunt prinse in ReportsController.

5. demonstratie
   - R1: alege un user cu istoric si o perioada care include cel putin o prietenie sau
     cerere; verifica si o perioada fara activitate -> mesaj "No history in this period.".
   - R2: schimba N in spinner si regenereaza.
   - R3: alege un user fara prieteni -> mesaj "No friend suggestions for this user.".
   - R4: PieChart-ul arata distributia PENDING/APPROVED/REJECTED, BarChart-ul numarul de
     prietenii noi pe fiecare luna.
