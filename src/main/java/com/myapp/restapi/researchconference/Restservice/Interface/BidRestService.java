package com.myapp.restapi.researchconference.Restservice.Interface;

import com.myapp.restapi.researchconference.DTO.BidDTO;
import com.myapp.restapi.researchconference.Exception.IllegalAccessException;
import com.myapp.restapi.researchconference.entity.Bid.Bid;

import java.util.List;

public interface BidRestService {
    List<BidDTO> findAllBidByStatus(String status);

    List<BidDTO> findMyBidByStatus(int reviewerID, String status);

    long findMyTotalAcceptedBid(int reviewerID);
    List<BidDTO> findMyAcceptedBid(int reviewerID, int pageNumber);
    List<BidDTO> findMyCompletedBid(int reviewerID, int pageNumber);
    List<BidDTO> findAllBidsByPaperID(int paperID);




    BidDTO addBid(Bid bid, int reviewerID);
    boolean deleteBid(int bidID, int reviewerID, boolean isConference) throws IllegalAccessException;

    boolean acceptBid(int bidID);
    boolean rejectBid(int bidID);
    boolean cancelBid(int bidID);

}
