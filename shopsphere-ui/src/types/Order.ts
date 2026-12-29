export type OrderStatus =
    | 'PENDING_PAYMENT'
    | 'CONFIRMED'
    | 'PAYMENT_FAILED'
    | 'CANCELLED';

export interface CreateOrderRequest {
    cartId: string;
}

export interface OrderItem {
    id: string;
    productId: string;
    productName: string;
    sku: string;
    imageUrl?: string;
    quantity: number;
    unitPrice: number;
    subtotal: number;
}

export interface OrderResponse {
    id: string;
    cartId: string;
    customerId: string;
    items: OrderItem[];
    status: OrderStatus;
    totalAmount: number;
}