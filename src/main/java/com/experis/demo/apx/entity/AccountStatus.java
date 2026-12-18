package com.experis.demo.apx.entity;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Estado operativo de la cuenta bancaria")
public enum AccountStatus {

	@Schema(description = "Cuenta activa y habilitada para operar")
	ACTIVE,

	@Schema(description = "Cuenta bloqueada temporalmente")
	BLOCKED,

	@Schema(description = "Cuenta cerrada")
	CLOSED

}
