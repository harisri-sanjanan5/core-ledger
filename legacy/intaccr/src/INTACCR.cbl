       IDENTIFICATION DIVISION.
       PROGRAM-ID. INTACCR.
       AUTHOR. AURENOR-CORE-BANKING.
      *================================================================*
      * INTACCR   DAILY CREDIT-INTEREST ACCRUAL                        *
      *                                                                *
      * READS     ACCTBAL   ONE RECORD PER INTEREST-BEARING ACCOUNT    *
      * WRITES    ACCRUAL   ONE RECORD PER ACCOUNT WITH ACCRUAL > 0    *
      * PARM      RUN_DATE  YYYYMMDD, FROM THE ENVIRONMENT             *
      *                                                                *
      * DAILY ACCRUAL = BALANCE * ANNUAL RATE / DAY-COUNT BASIS        *
      *                                                                *
      * RETURN    0  NORMAL                                            *
      *           4  ONE OR MORE RECORDS SKIPPED (SEE W001)            *
      *          16  PARAMETER OR FILE ERROR                           *
      *                                                                *
      * HISTORY   1998-03  INITIAL VERSION                             *
      *           2009-11  BASIS FIELD ADDED FOR 365-DAY PRODUCTS      *
      *           2016-07  CONTROL TOTALS ADDED (AUDIT FINDING 16-114) *
      *           2026-05  INPUT NOW PRODUCED BY CORE-LEDGER EXPORT    *
      *================================================================*
       ENVIRONMENT DIVISION.
       INPUT-OUTPUT SECTION.
       FILE-CONTROL.
           SELECT ACCTBAL-FILE ASSIGN TO "ACCTBAL"
               ORGANIZATION IS LINE SEQUENTIAL
               FILE STATUS IS WS-ACCTBAL-STATUS.
           SELECT ACCRUAL-FILE ASSIGN TO "ACCRUAL"
               ORGANIZATION IS LINE SEQUENTIAL
               FILE STATUS IS WS-ACCRUAL-STATUS.

       DATA DIVISION.
       FILE SECTION.
       FD  ACCTBAL-FILE.
       COPY ACCTREC.

       FD  ACCRUAL-FILE.
       01  ACCRUAL-LINE                PIC X(37).

       WORKING-STORAGE SECTION.
       01  WS-ACCTBAL-STATUS           PIC X(02).
       01  WS-ACCRUAL-STATUS           PIC X(02).
       01  WS-EOF-SWITCH               PIC X(01) VALUE "N".
           88  END-OF-FILE                       VALUE "Y".
       01  WS-RUN-DATE                 PIC X(08) VALUE SPACES.
       01  WS-DAILY-ACCRUAL            PIC 9(09)V99.

       01  WS-COUNTERS.
           05  WS-READ-COUNT           PIC 9(07) VALUE ZERO.
           05  WS-WRITE-COUNT          PIC 9(07) VALUE ZERO.
           05  WS-SKIP-COUNT           PIC 9(07) VALUE ZERO.
           05  WS-TOTAL-ACCRUAL        PIC 9(11)V99 VALUE ZERO.

       01  WS-OUT-REC.
           05  OUT-ACCT-NO             PIC X(10).
           05  FILLER                  PIC X(01) VALUE SPACE.
           05  OUT-RUN-DATE            PIC X(08).
           05  FILLER                  PIC X(01) VALUE SPACE.
           05  OUT-PRODUCT             PIC X(04).
           05  FILLER                  PIC X(01) VALUE SPACE.
           05  OUT-ACCRUAL             PIC 9(09).99.

       01  WS-DISPLAY-TOTAL            PIC Z(10)9.99.

       PROCEDURE DIVISION.
       0000-MAIN.
           PERFORM 1000-INITIALISE
           PERFORM 2000-PROCESS-RECORD UNTIL END-OF-FILE
           PERFORM 9000-FINALISE
           STOP RUN.

       1000-INITIALISE.
           ACCEPT WS-RUN-DATE FROM ENVIRONMENT "RUN_DATE"
           IF WS-RUN-DATE = SPACES
               DISPLAY "INTACCR E001 RUN_DATE NOT SET"
               MOVE 16 TO RETURN-CODE
               STOP RUN
           END-IF
           OPEN INPUT ACCTBAL-FILE
           IF WS-ACCTBAL-STATUS NOT = "00"
               DISPLAY "INTACCR E002 OPEN ACCTBAL FAILED, STATUS "
                   WS-ACCTBAL-STATUS
               MOVE 16 TO RETURN-CODE
               STOP RUN
           END-IF
           OPEN OUTPUT ACCRUAL-FILE
           IF WS-ACCRUAL-STATUS NOT = "00"
               DISPLAY "INTACCR E003 OPEN ACCRUAL FAILED, STATUS "
                   WS-ACCRUAL-STATUS
               MOVE 16 TO RETURN-CODE
               STOP RUN
           END-IF
           PERFORM 8000-READ-ACCTBAL.

       2000-PROCESS-RECORD.
           ADD 1 TO WS-READ-COUNT
           IF AB-BASIS NOT = 360 AND AB-BASIS NOT = 365
               DISPLAY "INTACCR W001 INVALID BASIS " AB-BASIS
                   " ACCOUNT " AB-ACCT-NO " SKIPPED"
               ADD 1 TO WS-SKIP-COUNT
           ELSE
               COMPUTE WS-DAILY-ACCRUAL =
                   AB-BALANCE * AB-RATE / AB-BASIS
               IF WS-DAILY-ACCRUAL > ZERO
                   PERFORM 3000-WRITE-ACCRUAL
               END-IF
           END-IF
           PERFORM 8000-READ-ACCTBAL.

       3000-WRITE-ACCRUAL.
           MOVE AB-ACCT-NO       TO OUT-ACCT-NO
           MOVE WS-RUN-DATE      TO OUT-RUN-DATE
           MOVE AB-PRODUCT       TO OUT-PRODUCT
           MOVE WS-DAILY-ACCRUAL TO OUT-ACCRUAL
           WRITE ACCRUAL-LINE FROM WS-OUT-REC
           ADD 1 TO WS-WRITE-COUNT
           ADD WS-DAILY-ACCRUAL TO WS-TOTAL-ACCRUAL.

       8000-READ-ACCTBAL.
           READ ACCTBAL-FILE
               AT END SET END-OF-FILE TO TRUE
           END-READ.

       9000-FINALISE.
           CLOSE ACCTBAL-FILE ACCRUAL-FILE
           MOVE WS-TOTAL-ACCRUAL TO WS-DISPLAY-TOTAL
           DISPLAY "INTACCR I001 RUN DATE         " WS-RUN-DATE
           DISPLAY "INTACCR I002 RECORDS READ     " WS-READ-COUNT
           DISPLAY "INTACCR I003 ACCRUALS WRITTEN " WS-WRITE-COUNT
           DISPLAY "INTACCR I004 RECORDS SKIPPED  " WS-SKIP-COUNT
           DISPLAY "INTACCR I005 TOTAL ACCRUAL    " WS-DISPLAY-TOTAL
           IF WS-SKIP-COUNT > ZERO
               MOVE 4 TO RETURN-CODE
           END-IF.
