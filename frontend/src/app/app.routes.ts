import { Routes } from '@angular/router';
import { authGuard, roleGuard } from './core/auth.guard';
import { AdminAuctionDetail } from './pages/admin-auction-detail/admin-auction-detail';
import { AdminHome } from './pages/admin-home/admin-home';
import { Login } from './pages/login/login';
import { OrganizerAuctionDetail } from './pages/organizer-auction-detail/organizer-auction-detail';
import { OrganizerHome } from './pages/organizer-home/organizer-home';
import { Users } from './pages/users/users';

export const routes: Routes = [
  { path: 'login', component: Login },
  {
    path: 'admin/auctions',
    component: AdminHome,
    canActivate: [authGuard, roleGuard('ADMIN')]
  },
  {
    path: 'admin/auctions/:id',
    component: AdminAuctionDetail,
    canActivate: [authGuard, roleGuard('ADMIN')]
  },
  {
    path: 'admin/users',
    component: Users,
    canActivate: [authGuard, roleGuard('ADMIN')]
  },
  {
    path: 'organizer/auctions',
    component: OrganizerHome,
    canActivate: [authGuard, roleGuard('ORGANIZER')]
  },
  {
    path: 'organizer/auctions/:id',
    component: OrganizerAuctionDetail,
    canActivate: [authGuard, roleGuard('ORGANIZER')]
  },
  { path: '', pathMatch: 'full', redirectTo: 'login' },
  { path: '**', redirectTo: 'login' }
];