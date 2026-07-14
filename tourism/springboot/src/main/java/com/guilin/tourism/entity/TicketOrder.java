package com.guilin.tourism.entity;
import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @TableName("ticket_order")
public class TicketOrder {
    @TableId(type = IdType.AUTO) private Long id;
    private String orderNo;
    private Long userId;
    private Long planId;
    private Long ticketId;
    private Long spotId;
    private String ticketName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalAmount;
    private String status;
    private String paymentMethod;
    private String contactName;
    private String contactPhone;
    private LocalDate visitDate;
    private LocalDateTime payTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
