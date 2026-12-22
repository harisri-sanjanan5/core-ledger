package com.aurenor.ledger.domain;

/**
 * General-ledger category. Determines which side increases the balance:
 * assets and expenses are debit-normal; liabilities, equity and income are credit-normal.
 * Customer deposit accounts are liabilities of the bank.
 */
public enum AccountCategory {
    ASSET(Side.DEBIT),
    LIABILITY(Side.CREDIT),
    EQUITY(Side.CREDIT),
    INCOME(Side.CREDIT),
    EXPENSE(Side.DEBIT);

    private final Side normalSide;

    AccountCategory(Side normalSide) {
        this.normalSide = normalSide;
    }

    public Side normalSide() {
        return normalSide;
    }
}
