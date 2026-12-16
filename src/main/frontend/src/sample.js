// Sample data used only in ?preview mode (no backend needed) for design sign-off.
export const SAMPLE_WINDOW = {
  clientId: 'dh-fdx-client-registrar-2',
  clientName: 'Acme Finance',
  state: 'preview-state',
  scopes:
    'fdx:accountbasic:read fdx:accountdetailed:read fdx:transactions:read fdx:statements:read fdx:customercontact:read openid',
  sharingDuration: 31536000,
  durationType: 'TIME_BOUND',
  amendConsent: false,
  prevConsentId: '',
  prevAccountIds: '',
};

export const SAMPLE_ACCOUNTS = [
  { accountId: '10001', nickname: 'Everyday Checking', accountType: 'CHECKING', accountCategory: 'DEPOSIT_ACCOUNT', productName: 'Cash Management', accountNumberDisplay: '3223', currentBalance: 4984.46, currency: { currencyCode: 'USD' } },
  { accountId: '20001', nickname: 'Home Mortgage', accountType: 'MORTGAGE', accountCategory: 'LOAN_ACCOUNT', productName: 'Home Loan', accountNumberDisplay: '9979', currentBalance: -182340.12, currency: { currencyCode: 'USD' } },
  { accountId: '3746272', nickname: 'Growth Portfolio', accountType: 'BROKERAGE', accountCategory: 'INVESTMENT_ACCOUNT', productName: 'Invest Trade', accountNumberDisplay: '4403', currentBalance: 28750.9, currency: { currencyCode: 'USD' } },
  { accountId: '5326884', nickname: 'Business Rewards Card', accountType: 'CREDIT_CARD', accountCategory: 'CREDIT_CARD', productName: 'Credit Card', accountNumberDisplay: '6884', currentBalance: -1245.3, currency: { currencyCode: 'USD' } },
];
