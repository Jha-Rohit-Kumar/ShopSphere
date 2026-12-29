import { orderApiClient } from './apiClient';
import type {
    CreateOrderRequest,
    OrderResponse
} from '../types/Order';

const ORDER_API = '/api/v1/order';

export const createOrder = async (
    request: CreateOrderRequest,
    idempotencyKey: string
): Promise<OrderResponse> => {

    const response = await orderApiClient.post<OrderResponse>(
        ORDER_API,
        request,
        {
            headers: {
                'Idempotency-Key': idempotencyKey
            }
        }
    );

    return response.data;
};