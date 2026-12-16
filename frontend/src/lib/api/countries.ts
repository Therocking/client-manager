const BASE = import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080';

export interface Country {
  isoCode: string;
  name: string;
  capitalCity: string;
  phoneCode: string;
  continentCode: string;
  currencyCode: string;
  flagUrl: string;
  languages: { isoCode: string; name: string }[];
}

export interface PostalPlace {
  name: string;
  state: string;
  latitude: string;
  longitude: string;
}

export interface PostalCodeInfo {
  countryCode: string;
  country: string;
  postalCode: string;
  places: PostalPlace[];
}

async function json<T>(res: Response): Promise<T> {
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error((err as { message?: string }).message ?? `HTTP ${res.status}`);
  }
  return res.json();
}

export const countriesApi = {
  get: (isoCode: string): Promise<Country> =>
    fetch(`${BASE}/api/v1/countries/${encodeURIComponent(isoCode)}`).then(json<Country>),

  postalCode: (isoCode: string, postalCode: string): Promise<PostalCodeInfo> =>
    fetch(
      `${BASE}/api/v1/countries/${encodeURIComponent(isoCode)}/postal-codes/${encodeURIComponent(postalCode)}`,
    ).then(json<PostalCodeInfo>),
};
