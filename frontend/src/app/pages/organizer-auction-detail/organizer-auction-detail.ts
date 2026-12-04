import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { API_URL } from '../../core/api';

interface BidEntry {
  id: number;
  bidderName: string;
  bidderContact: string | null;
  amount: number;
  placedAt: string;
}

interface LotItem {
  id: number;
  lotNumber: number;
  title: string;
  description: string | null;
  startingPrice: number;
  minIncrement: number;
  currentPrice: number;
  winnerName: string | null;
  status: 'OPEN' | 'SOLD' | 'UNSOLD';
  bids: BidEntry[];
}

interface AuctionWorkspace {
  id: number;
  title: string;
  description: string | null;
  category: string;
  status: 'DRAFT' | 'ACTIVE' | 'CLOSED' | 'CANCELLED';
  totalRevenue: number;
  items: LotItem[];
}

@Component({
  selector: 'app-organizer-auction-detail',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './organizer-auction-detail.html',
  styleUrl: './organizer-auction-detail.css'
})
export class OrganizerAuctionDetail {
  private http = inject(HttpClient);
  private route = inject(ActivatedRoute);

  auctionId = Number(this.route.snapshot.paramMap.get('id'));
  auction = signal<AuctionWorkspace | null>(null);
  errorMessage = signal('');
  editingItemId = signal<number | null>(null);
  selectedBidItemId = signal<number | null>(null);

  itemForm = new FormGroup({
    lotNumber: new FormControl<number>(1, { nonNullable: true, validators: [Validators.required, Validators.min(1)] }),
    title: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(150)] }),
    description: new FormControl('', { nonNullable: true }),
    startingPrice: new FormControl<number>(10, { nonNullable: true, validators: [Validators.required, Validators.min(0.01)] }),
    minIncrement: new FormControl<number>(1, { nonNullable: true, validators: [Validators.required, Validators.min(0.01)] })
  });

  bidForm = new FormGroup({
    bidderName: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(120)] }),
    bidderContact: new FormControl('', { nonNullable: true }),
    amount: new FormControl<number>(0, { nonNullable: true, validators: [Validators.required, Validators.min(0.01)] })
  });

  constructor() {
    this.reload();
  }

  startAuction() {
    this.errorMessage.set('');
    this.http.patch(`${API_URL}/organizer/auctions/${this.auctionId}/start`, {}).subscribe({
      next: () => this.reload(),
      error: (err: HttpErrorResponse) => this.errorMessage.set(err.error?.message ?? 'Could not start auction')
    });
  }

  closeAuction() {
    this.errorMessage.set('');
    this.http.patch(`${API_URL}/organizer/auctions/${this.auctionId}/close`, {}).subscribe({
      next: () => this.reload(),
      error: (err: HttpErrorResponse) => this.errorMessage.set(err.error?.message ?? 'Could not close auction')
    });
  }

  startEditItem(item: LotItem) {
    this.errorMessage.set('');
    this.editingItemId.set(item.id);
    this.itemForm.setValue({
      lotNumber: item.lotNumber,
      title: item.title,
      description: item.description ?? '',
      startingPrice: Number(item.startingPrice),
      minIncrement: Number(item.minIncrement)
    });
  }

  cancelEditItem() {
    this.editingItemId.set(null);
    const nextLot = (this.auction()?.items.length ?? 0) + 1;
    this.itemForm.reset({
      lotNumber: nextLot,
      title: '',
      description: '',
      startingPrice: 10,
      minIncrement: 1
    });
  }

  saveItem() {
    if (this.itemForm.invalid) {
      this.itemForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set('');
    const raw = this.itemForm.getRawValue();
    const payload = {
      lotNumber: Number(raw.lotNumber),
      title: raw.title,
      description: raw.description || null,
      startingPrice: Number(raw.startingPrice),
      minIncrement: Number(raw.minIncrement)
    };

    const currentItemId = this.editingItemId();
    const request$ = currentItemId
      ? this.http.put(`${API_URL}/organizer/items/${currentItemId}`, payload)
      : this.http.post(`${API_URL}/organizer/auctions/${this.auctionId}/items`, payload);

    request$.subscribe({
      next: () => {
        this.cancelEditItem();
        this.reload();
      },
      error: (err: HttpErrorResponse) => this.errorMessage.set(err.error?.message ?? 'Could not save item')
    });
  }

  deleteItem(itemId: number) {
    this.errorMessage.set('');
    this.http.delete(`${API_URL}/organizer/items/${itemId}`).subscribe({
      next: () => {
        if (this.editingItemId() === itemId) {
          this.cancelEditItem();
        }
        this.reload();
      },
      error: (err: HttpErrorResponse) => this.errorMessage.set(err.error?.message ?? 'Could not delete item')
    });
  }

  closeItem(itemId: number) {
    this.errorMessage.set('');
    this.http.patch(`${API_URL}/organizer/items/${itemId}/close`, {}).subscribe({
      next: () => this.reload(),
      error: (err: HttpErrorResponse) => this.errorMessage.set(err.error?.message ?? 'Could not close item')
    });
  }

  selectBidItem(item: LotItem) {
    this.selectedBidItemId.set(item.id);
    const suggested = item.bids.length > 0
      ? Number(item.currentPrice) + Number(item.minIncrement)
      : Number(item.startingPrice);
    this.bidForm.reset({
      bidderName: '',
      bidderContact: '',
      amount: suggested
    });
  }

  submitBid(itemId: number) {
    if (this.bidForm.invalid) {
      this.bidForm.markAllAsTouched();
      return;
    }
    this.errorMessage.set('');
    const raw = this.bidForm.getRawValue();
    this.http.post(`${API_URL}/organizer/items/${itemId}/bids`, {
      bidderName: raw.bidderName,
      bidderContact: raw.bidderContact || null,
      amount: Number(raw.amount)
    }).subscribe({
      next: () => {
        this.bidForm.reset({ bidderName: '', bidderContact: '', amount: 0 });
        this.selectedBidItemId.set(null);
        this.reload();
      },
      error: (err: HttpErrorResponse) => this.errorMessage.set(err.error?.message ?? 'Could not place bid')
    });
  }

  private reload() {
    this.http.get<AuctionWorkspace>(`${API_URL}/organizer/auctions/${this.auctionId}`).subscribe({
      next: (data) => {
        this.auction.set(data);
        if (!this.editingItemId() && !this.itemForm.dirty) {
          this.itemForm.patchValue({ lotNumber: data.items.length + 1 });
        }
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage.set(err.error?.message ?? 'Could not load auction');
      }
    });
  }
}