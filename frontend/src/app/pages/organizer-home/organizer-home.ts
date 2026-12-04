import { HttpClient } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/api';
import { AuthService } from '../../core/auth.service';

interface OrganizerAuction {
  id: number;
  title: string;
  category: string;
  startTime: string;
  endTime: string;
  status: 'DRAFT' | 'ACTIVE' | 'CLOSED' | 'CANCELLED';
}

@Component({
  selector: 'app-organizer-home',
  imports: [RouterLink],
  templateUrl: './organizer-home.html',
  styleUrl: './organizer-home.css'
})
export class OrganizerHome {
  private http = inject(HttpClient);
  private auth = inject(AuthService);

  fullName = this.auth.fullName();
  auctions = signal<OrganizerAuction[]>([]);
  errorMessage = signal('');

  openAuctions = computed(() =>
    this.auctions().filter(a => a.status === 'DRAFT' || a.status === 'ACTIVE')
  );

  finishedAuctions = computed(() =>
    this.auctions().filter(a => a.status === 'CLOSED' || a.status === 'CANCELLED')
  );

  constructor() {
    this.http.get<OrganizerAuction[]>(`${API_URL}/organizer/auctions`).subscribe({
      next: (data) => this.auctions.set(data),
      error: () => this.errorMessage.set('Could not load auctions')
    });
  }

  logout() {
    this.auth.logout();
  }
}