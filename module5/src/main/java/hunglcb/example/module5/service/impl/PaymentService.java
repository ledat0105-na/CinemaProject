package hunglcb.example.module5.service.impl;

import hunglcb.example.module5.entity.Payment;
import hunglcb.example.module5.repository.PaymentRepository;
import hunglcb.example.module5.service.IPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
public class PaymentService implements IPaymentService {
    private final PaymentRepository paymentRepository;

    public PaymentService(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    public Payment getById(Integer id) {
        return paymentRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Không tìm thấy payment id = " + id));
    }
}
