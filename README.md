# Tema 2 Task Manager

## Rezumat
Aplicatia este un task manager simplu. Are functionalitatile CRUD, si posibilitatea de a vedea task-urile marcate ca fiind finalizate. Pe parte de notificari, am ales si notificari locale si push, pentru a experimenta putin cu ambele tipuri. Cele locale sunt foarte basic, de tip timer, in timp ce la cele push am urmat un fel de reminder periodic, zilnic poate care sa reaminteasca sa nu uiti ce ai de facut. Pentru notificarile push am folosit firebase.


## Firebase

Pentru conectarea la Firebase, aplicatia a fost inregistrata in Firebase Console, iar fisierul google-services.json a fost pus in folderul app al proiectului. In fisierul build.gradle.kts la nivel de proiect a fost declarat plugin-ul com.google.gms.google-services versiunea 4.4.4, care a fost apoi aplicat in modulul app.

In Firebase Console a fost activata baza de date Cloud Firestore in modul Test, ceea ce a permis testarea rapida a citirii si scrierii fara un modul separat de autentificare. Toate task-urile sunt salvate intr-o singura colectie numita tasks.

![firebase](<Screenshot 2026-12-20 183131.png>)

## Structura

Modelul de date este definit in fisierul Task.kt printr-o clasa data class cu valori implicite pentru fiecare camp. Campurile sunt id de tip String, title de tip String, description de tip String, completed de tip Boolean si timerTriggerAt de tip Long, unde este pastrat momentul in milisecunde la care trebuie sa expire timer-ul sau 0 daca task-ul nu are timer. S-a ales numele completed in locul unui nume care incepe cu is, cum ar fi isDone, deoarece Firestore trateaza proprietatile Kotlin cu prefixul is intr-un mod care poate incurca maparea campurilor.

Gestinarea notificarilor si a timerelor este centralizata in obiectul NotificationHelper.kt. Acesta creeaza canalul de notificari tasks_channel cu numele Task Notifications. Functia showNotification verifica mai intai daca utilizatorul a acordat permisiunea POST_NOTIFICATIONS pe Android 13 sau mai nou, apoi construieste si afiseaza notificarea cu ajutorul NotificationCompat. Tot aici se gasesc functiile scheduleTimer, cancelTimer si formatTime. Functia scheduleTimer foloseste AlarmManager cu setExactAndAllowWhileIdle atunci cand aplicatia are voie sa seteze alarme exacte.

In fisierul AndroidManifest.xml au fost declarate permisiunile POST_NOTIFICATIONS si SCHEDULE_EXACT_ALARM.

## Ferestrele aplicatiei

Aplicatia este impartita in trei ferestre distincte, implementate fiecare ca o clasa Activity separata.

Prima fereastra este MainActivity.kt, care afiseaza lista de task-uri active sub titlul My Tasks. La pornire, aceasta creeaza canalul de notificari, cere permisiunea pentru notificari daca ruleaza pe Android 13 sau mai nou si logheaza token-ul FCM in Logcat. Datele sunt citite in timp real dintr-un listener Firestore atasat colectiei tasks, care este eliberat corect in onDispose. Filtrarea dupa campul completed egal cu false se face direct in codul Kotlin, astfel incat si documentele mai vechi care nu aveau initial acest camp sa fie afisate normal. Fiecare card arata o casuta Checkbox pentru marcarea ca finalizat, titlul, descrierea daca exista si starea timer-ului. Bifarea casutei anuleaza timer-ul asociat si seteaza completed pe true in Firestore. In bara de sus exista butonul Finished care duce catre ecranul cu task-uri terminate, in coltul din dreapta jos se afla butonul plus pentru adaugarea unui task nou, iar apasarea pe un card deschide fereastra de editare.

![main](<Screenshot 2026-12-20 183022.png>)

A doua fereastra este TaskDetailActivity.kt si indeplineste rolul de adaugare editare si stergere. Contine campuri pentru titlu si descriere, precum si o sectiune pentru setarea timer-ului cu trei variante rapide de 10 secunde, 1 minut si 5 minute, un buton Clear pentru eliminarea timer-ului si un camp optional unde utilizatorul poate introduce un numar personalizat de minute.

A treia fereastra este CompletedTasksActivity.kt, cu titlul Finished Tasks. Aceasta urmareste aceeasi colectie tasks din Firestore si afiseaza doar task-urile cu campul completed setat pe true. Titlul acestora apare taiat cu o linie, iar pe fiecare card exista doua actiuni simple: butonul Restore, care muta task-ul inapoi in lista activa setand completed pe false, si butonul Delete, care anuleaza orice eventual timer si sterge definitiv documentul din Firestore. In bara de sus exista butonul Back pentru intoarcerea in ecranul principal.

![second](<Screenshot 2026-12-20 183044.png>)


## Testarea notificarilor

Pentru ca notificarile push prin Firebase Cloud Messaging sa functioneze, aplicatia a fost rulata pe un emulator cu Google Play Services inclus si conexiune la internet. Dupa acordarea permisiunii de notificari la prima deschidere, s-a copiat token-ul afisat in Logcat la filtrarea dupa FCM_TOKEN. Din Firebase Console, in sectiunea Messaging, a fost creata o campanie de test Firebase Notification messages, s-au completat titlul si textul mesajului, apoi s-a folosit optiunea Send test message cu token-ul copiat. Notificarea a ajuns corect atat cand aplicatia era inchisa in fundal, cat si cand era deschisa pe ecran.

![notif](<Screenshot 2026-12-20 182834.png>)

Pentru notificarile locale s-au verificat ambele situatii: notificarea afisata imediat la salvarea sau actualizarea unui task fara timer si notificarea afisata la expirarea timer-ului de 10 secunde. 