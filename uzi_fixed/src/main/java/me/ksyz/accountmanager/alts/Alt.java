// not rat bro XD
package me.ksyz.accountmanager.alts;

import me.ksyz.accountmanager.auth.Account;

/**
 * Represents a stored alternate account.
 * Mirrors the femboy.astwalis Alt design, adapted for the uzi/snipinko stack.
 */
public class Alt {

    private AltGUI  altGUI;
    private String  token;
    private String  uuid;
    private String  name;
    private boolean premium;

    // ── Constructors ──────────────────────────────────────────────────────

    public Alt(String name, String token, String uuid, boolean premium) {
        this.altGUI  = new AltGUI();
        this.name    = name;
        this.token   = token;
        this.uuid    = uuid;
        this.premium = premium;
    }

    public Alt(String name, String token, String uuid) {
        this(name, token, uuid, !token.isEmpty());
    }

    /** Build from the existing Account model (keeps the auth pipeline intact). */
    public Alt(Account account) {
        this.altGUI  = new AltGUI();
        this.name    = account.getUsername();
        this.token   = account.getAccessToken();
        this.uuid    = "";   // Account doesn't store UUID — skin lookup falls back gracefully
        this.premium = !account.getAccessToken().isEmpty();
    }

    // ── Getters / setters ─────────────────────────────────────────────────

    public AltGUI  getAltGUI()           { return altGUI;  }
    public void    setAltGUI(AltGUI g)   { altGUI  = g;    }

    public String  getName()             { return name;    }
    public void    setName(String n)     { name    = n;    }

    public String  getToken()            { return token;   }
    public void    setToken(String t)    { token   = t;    }

    public String  getUuid()             { return uuid;    }
    public void    setUuid(String u)     { uuid    = u;    }

    public boolean isPremium()           { return premium; }
    public void    setPremium(boolean p) { premium = p;    }
}
