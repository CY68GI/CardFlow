package com.example.cardflow;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class WrongCountRulesTest {

    @Test
    public void mistakeRuleIncrementsByExactlyOneForAnyFailedAttempt() {
        assertEquals(1, WrongCountRules.afterMistake(0));
        assertEquals(2, WrongCountRules.afterMistake(1));
        assertEquals(3, WrongCountRules.afterMistake(2));
    }

    @Test
    public void confirmKnownDoesNotChangeWrongCount() {
        assertEquals(0, WrongCountRules.afterConfirmedKnown(0));
        assertEquals(2, WrongCountRules.afterConfirmedKnown(2));
        assertEquals(3, WrongCountRules.afterMistake(
                WrongCountRules.afterConfirmedKnown(2)));
    }

    @Test(expected = IllegalArgumentException.class)
    public void negativeWrongCountIsRejected() {
        WrongCountRules.afterMistake(-1);
    }
}