package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "AccountListResponse", description = "Listado de cuentas bancarias disponibles")
public record AccountListResponse(

		@Schema(description = "Cuentas bancarias registradas")
		List<AccountResponse> data,

		@Schema(description = "Número total de cuentas devueltas", example = "4")
		int total

) {

	public static AccountListResponse of(List<AccountResponse> accounts) {
		List<AccountResponse> safeList = accounts == null ? List.of() : List.copyOf(accounts);
		return new AccountListResponse(safeList, safeList.size());
	}

}
