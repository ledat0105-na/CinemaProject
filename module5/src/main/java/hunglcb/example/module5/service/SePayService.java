package hunglcb.example.module5.service;

import hunglcb.example.module5.dto.request.SePayCreateRequest;
import hunglcb.example.module5.dto.response.SePayResponse;

public interface SePayService {
    SePayResponse createPaymentQR(String orderId, Integer amount, String description);
}

