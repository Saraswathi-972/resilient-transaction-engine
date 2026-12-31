import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface TransactionRequest {
  transactionId: string;
  accountId: string;
  transactionType: 'CREDIT' | 'DEBIT' | 'REVERSAL';
  amount: number;
  currency: string;
  sequenceNumber: number;
  requestId: string;
}

@Injectable({
  providedIn: 'root'
})
export class TransactionService {

  private http = inject(HttpClient);

  private readonly apiUrl =
    'http://localhost:8080/api/v1/transactions';

  submitTransaction(request: TransactionRequest): Observable<unknown> {
    return this.http.post(this.apiUrl, request);
  }

  getTransaction(transactionId: string): Observable<unknown> {
    return this.http.get(`${this.apiUrl}/${transactionId}`);
  }

  getAccountBalance(accountId: string): Observable<unknown> {
    return this.http.get(
      `${this.apiUrl}/accounts/${accountId}/balance`
    );
  }

  processBatch(fileName: string): Observable<unknown> {
    return this.http.post(
      `http://localhost:8080/api/v1/batch/process?fileName=${encodeURIComponent(fileName)}`,
      {}
    );
  }
}
