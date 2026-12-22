package cl.nheox.quests

/** The kind of computer this is, for the few things a Mac does its own way. */
public object Os {
    public val isMac: Boolean = System.getProperty("os.name").orEmpty().startsWith("Mac")
}
