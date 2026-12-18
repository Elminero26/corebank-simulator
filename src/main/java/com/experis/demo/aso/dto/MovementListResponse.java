package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(name = "MovementListResponse", description = "Respuesta paginable/colección de movimientos bancarios")
public record MovementListResponse(

		@Schema(description = "Listado de movimientos que cumplen los criterios de búsqueda")
		List<MovementResponse> data,

		@Schema(description = "Número total de movimientos devueltos", example = "2")
		int total

) {

	public static MovementListResponse of(List<MovementResponse> movements) {
		List<MovementResponse> safeList = movements == null ? List.of() : List.copyOf(movements);
		return new MovementListResponse(safeList, safeList.size());
	}

}
