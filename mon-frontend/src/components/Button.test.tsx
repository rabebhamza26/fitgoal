// src/components/Button.test.tsx
import { render, screen, fireEvent } from '@testing-library/react';
import { describe, it, expect, vi } from 'vitest';
import { Button } from './Button';

describe('Button', () => {
  it('appelle la fonction onClick quand on clique dessus', () => {
    const handleClick = vi.fn();
    render(<Button onClick={handleClick}>Cliquez-moi</Button>);
    
    fireEvent.click(screen.getByText('Cliquez-moi'));
    expect(handleClick).toHaveBeenCalledTimes(1);
  });
});