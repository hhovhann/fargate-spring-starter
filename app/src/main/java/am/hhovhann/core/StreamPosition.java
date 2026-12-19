package am.hhovhann.core;

/** How far we have read the event stream of one hotel chain. */
public record StreamPosition(String chain, String position) {}
