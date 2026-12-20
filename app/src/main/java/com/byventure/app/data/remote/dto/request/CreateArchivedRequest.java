package com.byventure.app.data.remote.dto.request;

public final class CreateArchivedRequest {
    private final long trevelID;

    public CreateArchivedRequest(Long trevelID){
        this.trevelID = trevelID;
    }

    public Long getTravelID(){
        return trevelID;
    }

}
