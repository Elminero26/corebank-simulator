package com.experis.demo.aso.service;

import com.experis.demo.aso.dto.CreateTransferRequest;
import com.experis.demo.aso.dto.TransferResponse;

public interface TransferService {

	TransferResponse executeTransfer(CreateTransferRequest request);

}
