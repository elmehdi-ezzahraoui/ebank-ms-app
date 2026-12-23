import { TestBed } from '@angular/core/testing';

import { Loading } from './loading';

describe('Loading', () => {
  let service: Loading;

  beforeEach(() => {
    TestBed.configureTestingModule({});
    service = TestBed.inject(Loading);
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('keeps the global loading state active until every request has finished', () => {
    service.setLoading();
    service.setLoading();

    service.setUnloading(false);
    expect(service.isLoading()).toBe(true);

    service.setUnloading(false);
    expect(service.isLoading()).toBe(false);
  });
});
