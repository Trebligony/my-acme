package com.acme.supportdesk.ticket;

/** P1 = outage / blocker, P2 = degraded, P3 = question or minor issue. SLA targets live in SlaPolicy. */
public enum Priority {
    P1,
    P2,
    P3
}
