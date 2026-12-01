package com.example.demo.repositories;

import com.example.demo.dtos.FotoTourDTO;
import com.example.demo.models.Tour;
import com.example.demo.models.TourImage;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TourImageRepository extends JpaRepository<TourImage, Long> {
    @Query("""
            select new com.example.demo.dtos.FotoTourDTO(f.tour.id, f.id, f.name, f.url, f.isPortrait)
            from TourImage f where f.tour.id in :idsTours
            order by f.tour.id, f.displayOrder, f.id
            """)
    List<FotoTourDTO> buscarMetadatos(@Param("idsTours") Collection<Long> idsTours);

    @Query("""
            select f.imageData as datos, f.contentType as tipo
            from TourImage f join f.tour t
            where f.id = :id and f.imageData is not null
              and ((t.isVisible = true and t.approvalState = :aprobado)
                   or t.supplier.user.email = :correoPropietario)
            """)
    Optional<Contenido> buscarContenido(@Param("id") Long id,
            @Param("aprobado") Tour.ApprovalState aprobado, @Param("correoPropietario") String correoPropietario);

    boolean existsByTour_Id(Long tourId);

    @Modifying
    @Query("update TourImage f set f.displayOrder = :orden, f.isPortrait = :portada where f.tour.id = :tourId and f.id = :id")
    void actualizarOrden(@Param("tourId") Long tourId, @Param("id") Long id,
                         @Param("orden") int orden, @Param("portada") boolean portada);

    @Modifying
    @Query("delete from TourImage f where f.tour.id = :tourId and f.id in :ids")
    void eliminarSeleccion(@Param("tourId") Long tourId, @Param("ids") Collection<Long> ids);

    interface Contenido {
        byte[] getDatos();
        String getTipo();
    }
}
