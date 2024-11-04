package com.ibs.ficosota.domino.ficosota_api.factory;

import com.ibs.session.DominoSessionManager;
import lotus.domino.NotesException;

public class DominoSessionManagerFactory {

    private String password;

    public DominoSessionManagerFactory(String password) {
        this.password = password;
    }

    public DominoSessionManager create() throws NotesException {
        return DominoSessionManager.getInstance(password);
    }
}
