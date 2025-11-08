package com.rental.service;

import com.rental.dto.AcceptInviteRequest;
import com.rental.dto.BulkInviteRequest;
import com.rental.dto.BulkInviteRowsRequest;

import org.springframework.http.ResponseEntity;

public interface InvitationService {
//    ResponseEntity<?> bulkInvite(BulkInviteRequest req, String createdBy);
	ResponseEntity<?> bulkInviteRows(BulkInviteRowsRequest req, String createdBy); // NEW
    ResponseEntity<?> resend(Long invitationId);
    ResponseEntity<?> revoke(Long invitationId);
    ResponseEntity<?> accept(AcceptInviteRequest req);
}
