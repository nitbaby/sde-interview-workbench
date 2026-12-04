import { useState, type ChangeEvent, type FormEvent } from 'react';
import { ApiError } from './api';
import { useCreateTrip } from './useTrips';
import { validateTrip, type FieldErrors, type TripFormValues } from './validation';

const EMPTY: TripFormValues = { destination: '', startDate: '', nights: '', travellers: '' };

export function TripForm() {
  const [values, setValues] = useState<TripFormValues>(EMPTY);
  const [errors, setErrors] = useState<FieldErrors>({});
  const [formError, setFormError] = useState<string | null>(null);
  const create = useCreateTrip();

  const onChange = (e: ChangeEvent<HTMLInputElement>) =>
    setValues((v) => ({ ...v, [e.target.name]: e.target.value }));

  function onSubmit(e: FormEvent) {
    e.preventDefault();

    const clientErrors = validateTrip(values);
    if (Object.keys(clientErrors).length > 0) {       // fail fast: no network call for input we know is bad
      setErrors(clientErrors);
      return;
    }
    setErrors({});
    setFormError(null);

    create.mutate(
      {
        destination: values.destination.trim(),
        startDate: values.startDate,
        nights: Number(values.nights),
        travellers: Number(values.travellers),
      },
      {
        onSuccess: () => setValues(EMPTY),
        onError: (err) => {
          if (err instanceof ApiError && err.status === 422) setErrors(err.errors as FieldErrors); // server rules the client cannot know
          else setFormError(`Could not save trip: ${err.message}`);
        },
      },
    );
  }

  const field = (name: keyof TripFormValues, label: string, type = 'text') => (
    <div>
      <label>
        {label}
        <input
          name={name}
          type={type}
          value={values[name]}
          onChange={onChange}
          aria-invalid={errors[name] ? true : undefined}
          aria-describedby={errors[name] ? `${name}-error` : undefined}
        />
      </label>
      {errors[name] && <p id={`${name}-error`} role="alert" className="error">{errors[name]}</p>}
    </div>
  );

  return (
    <form onSubmit={onSubmit} noValidate aria-label="Add trip">
      <h2>Add a trip</h2>
      {field('destination', 'Destination')}
      {field('startDate', 'Start date', 'date')}
      {field('nights', 'Nights', 'number')}
      {field('travellers', 'Travellers', 'number')}
      {formError && <p role="alert" className="error">{formError}</p>}
      <button type="submit" disabled={create.isPending}>{create.isPending ? 'Saving…' : 'Add trip'}</button>
    </form>
  );
}
