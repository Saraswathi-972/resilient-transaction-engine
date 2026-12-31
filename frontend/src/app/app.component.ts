import { Component, inject } from '@angular/core';
import { ReactiveFormsModule, FormBuilder, Validators } from '@angular/forms';
import { TransactionService } from './services/transaction.service';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';

interface BatchTransactionResult {
  transactionId: string;
  status: string;
  message: string;
}

interface BatchProcessingSummary {
  totalTransactions: number;
  processed: number;
  duplicates: number;
  pending: number;
  failed: number;
  results: BatchTransactionResult[];
}

interface TransactionDetails {
  transactionId: string;
  accountId: string;
  transactionType: string;
  amount: number;
  currency: string;
  sequenceNumber: number;
  status: string;
  retryCount: number;
}

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [ReactiveFormsModule, CommonModule, FormsModule],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {

  private fb = inject(FormBuilder);
  private transactionService = inject(TransactionService);

  loading = false;
  successMessage = '';
  errorMessage = '';

  searchTransactionId = '';
  searchLoading = false;
  searchedTransaction: TransactionDetails | null = null;
  searchError = '';

  accountId = '';
  balanceLoading = false;
  accountBalance: number | null = null;
  balanceError = '';

  batchLoading = false;
  batchSummary: BatchProcessingSummary | null = null;
  batchError = '';

  transactionForm = this.fb.group({
    transactionId: ['', Validators.required],
    accountId: ['', Validators.required],
    transactionType: ['CREDIT', Validators.required],
    amount: [null as number | null, [Validators.required, Validators.min(0.01)]],
    currency: ['INR', [Validators.required, Validators.pattern(/^[A-Z]{3}$/)]],
    sequenceNumber: [1, [Validators.required, Validators.min(1)]],
    requestId: ['', Validators.required]
  });

  submitTransaction(): void {
    this.successMessage = '';
    this.errorMessage = '';

    if (this.transactionForm.invalid) {
      this.transactionForm.markAllAsTouched();
      return;
    }

    this.loading = true;

    this.transactionService.submitTransaction(
      this.transactionForm.getRawValue() as {
        transactionId: string;
        accountId: string;
        transactionType: 'CREDIT' | 'DEBIT' | 'REVERSAL';
        amount: number;
        currency: string;
        sequenceNumber: number;
        requestId: string;
      }
    ).subscribe({
      next: (response) => {
        this.successMessage = 'Transaction submitted successfully!';
        this.loading = false;
        console.log('Transaction response:', response);
      },
      error: (error) => {
        this.errorMessage =
          error.error?.message || 'Unable to submit transaction.';
        this.loading = false;
      }
    });
  }
searchTransaction(): void {
  this.searchError = '';
  this.searchedTransaction = null;

  const transactionId = this.searchTransactionId.trim();

  if (!transactionId) {
    this.searchError = 'Please enter a transaction ID.';
    return;
  }

  this.searchLoading = true;

  this.transactionService.getTransaction(transactionId)
    .subscribe({
      next: (response) => {
        this.searchedTransaction = response as TransactionDetails;
        this.searchLoading = false;
      },
      error: (error) => {
        this.searchError =
          error.error?.message || 'Unable to find transaction.';
        this.searchLoading = false;
      }
    });
}

searchAccountBalance(): void {
  this.balanceError = '';
  this.accountBalance = null;

  const accountId = this.accountId.trim();

  if (!accountId) {
    this.balanceError = 'Please enter an account ID.';
    return;
  }

  this.balanceLoading = true;

  this.transactionService.getAccountBalance(accountId)
    .subscribe({
      next: (response) => {
        this.accountBalance = Number(response);
        this.balanceLoading = false;
      },
      error: (error) => {
        this.balanceError =
          error.error?.message || 'Unable to retrieve account balance.';
        this.balanceLoading = false;
      }
    });
}
activeTab: 'submit' | 'lookup' | 'balance' | 'batch' = 'submit';

setActiveTab(tab: 'submit' | 'lookup' | 'balance' | 'batch'): void {
  this.activeTab = tab;
}

processBatch(): void {
  this.batchLoading = true;
  this.batchSummary = null;
  this.batchError = '';

  this.transactionService.processBatch('transactions.json')
    .subscribe({
      next: (response) => {
        this.batchSummary = response as BatchProcessingSummary;
        this.batchLoading = false;
      },
      error: (error) => {
        this.batchError =
          error.error?.message || 'Batch processing failed.';
        this.batchLoading = false;
      }
    });
}
}
