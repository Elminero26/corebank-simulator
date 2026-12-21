package com.experis.demo.aso.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "PaginationMetadata", description = "Metadatos de paginación de la respuesta")
public record PaginationMetadata(

		@Schema(description = "Número de página actual (base 0)", example = "0")
		int page,

		@Schema(description = "Tamaño máximo de elementos por página", example = "10")
		int size,

		@Schema(description = "Número total de elementos que cumplen los filtros", example = "25")
		long totalElements,

		@Schema(description = "Número total de páginas disponibles", example = "3")
		int totalPages,

		@Schema(description = "Indica si es la primera página", example = "true")
		boolean first,

		@Schema(description = "Indica si es la última página", example = "false")
		boolean last,

		@Schema(description = "Indica si existe una página siguiente", example = "true")
		boolean hasNext,

		@Schema(description = "Indica si existe una página anterior", example = "false")
		boolean hasPrevious

) {
}
