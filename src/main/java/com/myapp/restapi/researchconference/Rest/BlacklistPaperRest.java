package com.myapp.restapi.researchconference.Rest;

import com.myapp.restapi.researchconference.Restservice.Interface.BlacklistRestService;
import com.myapp.restapi.researchconference.Util.GetDataFromJWT;
import com.myapp.restapi.researchconference.entity.Review.BlacklistPaper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("api")
@CrossOrigin(origins = "*")
public class BlacklistPaperRest {
    private final BlacklistRestService blacklistRestService;
    private final GetDataFromJWT getDataFromJWT;

    @Autowired
    public BlacklistPaperRest(BlacklistRestService blacklistRestService, GetDataFromJWT getDataFromJWT) {
        this.blacklistRestService = blacklistRestService;
        this.getDataFromJWT = getDataFromJWT;
    }


    @PostMapping("blacklist")
    public ResponseEntity<String> addBlackList(@RequestBody BlacklistPaper blacklistPaper, HttpServletRequest request){
        int reviewerID = getDataFromJWT.getID(request);
        boolean success = blacklistRestService.addBlackList(blacklistPaper, reviewerID);
        if (success)
            return ResponseEntity.ok("Successfully add to Blacklist");
        else
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unknown Error Occur");
    }

    @DeleteMapping("blacklist")
    public ResponseEntity<String> deleteBlackList(@RequestBody BlacklistPaper blacklistPaper, HttpServletRequest request){
        int reviewerID = getDataFromJWT.getID(request);
        boolean success = blacklistRestService.deleteBlackList(blacklistPaper, reviewerID);
        if (success)
            return ResponseEntity.ok("Successfully add to Blacklist");
        else
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unknown Error Occur");
    }

}
