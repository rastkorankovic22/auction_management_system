import { HttpClient } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { API_URL } from '../../core/api';

interface BidItem {
  id: number;
  bidderName: string;
  bidderContact: string | null;
  amount: number;
  placedAt: string;
}

interface AuctionLotDetail {
  id: number;
  lotNumber: number;
  title: string;
  startingPrice: number;
  minIncrement: number;
  currentPrice: number;
  winnerName: string | null;
  status: string;
  bids: BidItem[];
}

interface AuctionDetail {
  id: number;
  title: string;
  description: string | null;
  category: string;
  status: string;
  organizerName: string;
  totalRevenue: number;
  items: AuctionLotDetail[];
}

@Component({
  selector: 'app-admin-auction-detail',
  imports: [RouterLink],
  templateUrl: './admin-auction-detail.html',
  styleUrl: './admin-auction-detail.css'
})
export class AdminAuctionDetail {
  private http = inject(HttpClient);
  private route = inject(ActivatedRoute);

  detail = signal<AuctionDetail | null>(null);

  constructor() {
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.http.get<AuctionDetail>(`${API_URL}/admin/auctions/${id}`).subscribe({
        next: (data) => this.detail.set(data)
      });
    }
  }
}