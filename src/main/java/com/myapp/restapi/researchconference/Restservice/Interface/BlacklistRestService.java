package com.myapp.restapi.researchconference.Restservice.Interface;

import com.myapp.restapi.researchconference.entity.Review.BlacklistPaper;

public interface BlacklistRestService {
    boolean addBlackList(BlacklistPaper blacklistPaper, int reviewerID);

    boolean deleteBlackList(BlacklistPaper blacklistPaper, int reviewerID);

}
