package com.experis.demo.aso.controller;

import com.experis.demo.aso.dto.CreateTransferRequest;
import com.experis.demo.aso.dto.TransferResponse;
import com.experis.demo.aso.service.TransferService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TransferController implements TransferApi {

	private final TransferService transferService;

	public TransferController(TransferService transferService) {
		this.transferService = transferService;
	}

	@Override
	public ResponseEntity<TransferResponse> executeTransfer(CreateTransferRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(transferService.executeTransfer(request));
	}

}
