package com.example.demo.repositories;

import com.example.demo.models.Supplier;
import com.example.demo.models.Tour;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TourRepository extends JpaRepository<Tour, Long>  {
    /*
    @Query("""          
           SELECT new TourCardDTO(l.name, t.title, t.totalPrice)
           FORM Tour t
           JOIN t.location l
           WHERE t.isVisible = true
           AND t.approvalState = 'APROBADO'
    """)
    Page<TourCardDTO> findAllCards(Pageable pageable);
*/
    Page<Tour> findByApprovalStateAndIsVisibleTrue(Tour.ApprovalState approvalState, Pageable pageable);
    
    boolean existsByTitleAndSupplier(String title, Supplier supplier);
}
