      *================================================================*
      * ACCTREC   ACCOUNT BALANCE RECORD FOR END-OF-DAY BATCH          *
      * SOURCE    CORE-LEDGER  GET /API/V1/BATCH/ACCTBAL               *
      * LENGTH    39 BYTES, IMPLIED DECIMALS, NO SIGN                  *
      *================================================================*
       01  ACCT-BAL-REC.
           05  AB-ACCT-NO              PIC X(10).
           05  AB-PRODUCT              PIC X(04).
           05  AB-BALANCE              PIC 9(13)V99.
           05  AB-RATE                 PIC 9V9(06).
           05  AB-BASIS                PIC 9(03).
