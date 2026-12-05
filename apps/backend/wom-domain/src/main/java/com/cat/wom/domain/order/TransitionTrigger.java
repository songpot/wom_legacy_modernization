package com.cat.wom.domain.order;

/** Who asks for a transition. Manual transitions are never automatic. */
public enum TransitionTrigger {

    /** The application itself moves the order. */
    SYSTEM,
    /** An operator explicitly decided, through an audited action. */
    OPERATOR
}
