/**
 * ========================================
 * Snippet Studio Web 伴侣端 — 核心 UI 基础组件库
 * 专为 Tailwind CSS v4 与现代深色/浅色双态打造
 * 保证零第三方组件库断层、零类型报错、极速构建与极致交互质感
 * ========================================
 */

import React, { useState, useRef, useEffect, useCallback, forwardRef } from 'react';
import { X, ChevronDown, Loader2 } from 'lucide-react';

/* ── 1. Button 按钮组件 ── */
export interface ButtonProps extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'danger' | 'ghost' | 'flat' | 'light' | 'outline';
  color?: 'primary' | 'secondary' | 'danger' | 'default' | 'warning' | 'success';
  size?: 'sm' | 'md' | 'lg';
  isIconOnly?: boolean;
  fullWidth?: boolean;
  isLoading?: boolean;
  isDisabled?: boolean;
  startContent?: React.ReactNode;
  endContent?: React.ReactNode;
  spinner?: React.ReactNode;
  onPress?: () => void;
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(({
  children,
  className = '',
  variant = 'flat',
  color,
  size = 'md',
  isIconOnly = false,
  fullWidth = false,
  isLoading = false,
  isDisabled = false,
  startContent,
  endContent,
  spinner,
  onPress,
  onClick,
  ...props
}, ref) => {
  // 处理 color 与 variant 样式的正交组合映射
  let customStyle = '';
  if (color === 'danger') {
    if (variant === 'light' || variant === 'ghost') {
      customStyle = 'hover:bg-rose-500/10 text-rose-600 dark:text-rose-400 font-medium';
    } else if (variant === 'flat') {
      customStyle = 'bg-rose-500/10 hover:bg-rose-500/20 active:bg-rose-500/25 text-rose-600 dark:text-rose-400 font-medium border border-rose-500/20';
    } else {
      customStyle = 'bg-rose-600 hover:bg-rose-500 active:bg-rose-700 text-white font-medium border border-rose-500/30';
    }
  } else if (color === 'success') {
    if (variant === 'light' || variant === 'ghost') {
      customStyle = 'hover:bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 font-medium';
    } else if (variant === 'flat') {
      customStyle = 'bg-emerald-500/10 hover:bg-emerald-500/20 active:bg-emerald-500/25 text-emerald-700 dark:text-emerald-300 font-medium border border-emerald-500/20';
    } else {
      customStyle = 'bg-emerald-600 hover:bg-emerald-500 active:bg-emerald-700 text-white font-medium border border-emerald-500/30';
    }
  } else if (color === 'primary' && variant === 'flat') {
    customStyle = 'bg-blue-500/10 hover:bg-blue-500/20 active:bg-blue-500/25 text-blue-600 dark:text-blue-400 font-medium border border-blue-500/20';
  }

  // 尺寸样式
  const sizeStyles = {
    sm: isIconOnly ? 'h-8 w-8 p-1.5 text-xs' : 'h-8 px-3 text-xs gap-1.5',
    md: isIconOnly ? 'h-9 w-9 p-2 text-sm' : 'h-9 px-4 text-sm gap-2',
    lg: isIconOnly ? 'h-11 w-11 p-3 text-base' : 'h-11 px-5 text-base gap-2.5',
  }[size];

  // 基础变体样式
  const variantStyles = {
    primary: 'bg-blue-600 hover:bg-blue-500 active:bg-blue-700 text-white shadow-sm font-medium border border-blue-500/30',
    secondary: 'bg-slate-800/80 hover:bg-slate-700/80 active:bg-slate-900 text-slate-100 border border-slate-700/60 font-medium',
    danger: 'bg-rose-600 hover:bg-rose-500 active:bg-rose-700 text-white font-medium border border-rose-500/30',
    flat: 'bg-slate-100 hover:bg-slate-200 active:bg-slate-300 text-slate-800 dark:bg-slate-800/80 dark:hover:bg-slate-700/80 dark:active:bg-slate-900 dark:text-slate-200 font-medium border border-transparent dark:border-slate-700/40',
    ghost: 'hover:bg-slate-100 dark:hover:bg-slate-800/70 text-slate-700 dark:text-slate-300 font-medium',
    light: 'hover:bg-slate-100 dark:hover:bg-slate-800/70 text-slate-700 dark:text-slate-300 font-medium',
    outline: 'border border-slate-300 dark:border-slate-700 hover:bg-slate-100 dark:hover:bg-slate-800/60 text-slate-800 dark:text-slate-200 font-medium',
  }[variant] || '';

  const finalVariantStyle = customStyle || variantStyles;

  const disabled = isDisabled || isLoading;

  return (
    <button
      ref={ref}
      disabled={disabled}
      onClick={(e) => {
        if (disabled) return;
        if (onPress) onPress();
        if (onClick) onClick(e);
      }}
      className={`
        inline-flex items-center justify-center rounded-xl cursor-pointer select-none transition-all duration-150
        outline-none focus-visible:ring-2 focus-visible:ring-blue-500/50
        disabled:opacity-50 disabled:cursor-not-allowed disabled:pointer-events-none
        ${fullWidth ? 'w-full' : ''}
        ${sizeStyles}
        ${finalVariantStyle}
        ${className}
      `}
      {...props}
    >
      {isLoading ? (
        spinner || <Loader2 className="h-4 w-4 animate-spin" />
      ) : (
        <>
          {startContent}
          {children}
          {endContent}
        </>
      )}
    </button>
  );
});
Button.displayName = 'Button';

/* ── 2. Input 输入框组件 ── */
export interface InputProps extends Omit<React.InputHTMLAttributes<HTMLInputElement>, 'size'> {
  label?: string;
  size?: 'sm' | 'md' | 'lg';
  startContent?: React.ReactNode;
  endContent?: React.ReactNode;
  description?: string;
  error?: string;
  isRequired?: boolean;
  isClearable?: boolean;
  onClear?: () => void;
  onValueChange?: (val: string) => void;
}

export const Input = forwardRef<HTMLInputElement, InputProps>(({
  label,
  size = 'md',
  className = '',
  startContent,
  endContent,
  description,
  error,
  isRequired,
  isClearable,
  onClear,
  onValueChange,
  onChange,
  value,
  id,
  type = 'text',
  ...props
}, ref) => {
  const sizeClasses = {
    sm: 'h-8 text-xs px-2.5',
    md: 'h-9 text-sm px-3',
    lg: 'h-11 text-base px-3.5',
  }[size];

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    if (onValueChange) onValueChange(e.target.value);
    if (onChange) onChange(e);
  };

  return (
    <div className={`flex flex-col gap-1 w-full ${className}`}>
      {label && (
        <label htmlFor={id} className="text-xs font-medium text-slate-700 dark:text-slate-300">
          {label}
          {isRequired && <span className="text-rose-500 ml-0.5">*</span>}
        </label>
      )}
      <div className={`
        relative flex items-center w-full rounded-xl border transition-all duration-150
        bg-white dark:bg-slate-900/90
        border-slate-300 dark:border-slate-800
        focus-within:border-blue-500 focus-within:ring-2 focus-within:ring-blue-500/20
        ${error ? 'border-rose-500 dark:border-rose-500 focus-within:border-rose-500 focus-within:ring-rose-500/20' : ''}
      `}>
        {startContent && (
          <div className="flex items-center justify-center pl-3 text-slate-400 select-none">
            {startContent}
          </div>
        )}
        <input
          ref={ref}
          id={id}
          type={type}
          value={value}
          onChange={handleChange}
          className={`
            w-full bg-transparent text-slate-900 dark:text-slate-100 placeholder:text-slate-400 dark:placeholder:text-slate-500
            outline-none ${sizeClasses}
            ${startContent ? 'pl-2' : ''}
            ${endContent || (isClearable && value) ? 'pr-8' : ''}
          `}
          {...props}
        />
        {isClearable && value && (
          <button
            type="button"
            onClick={() => {
              if (onValueChange) onValueChange('');
              if (onClear) onClear();
            }}
            className="absolute right-2.5 p-0.5 rounded-full text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 transition-colors"
          >
            <X className="h-3.5 w-3.5" />
          </button>
        )}
        {endContent && (
          <div className="flex items-center justify-center pr-3 text-slate-400 select-none">
            {endContent}
          </div>
        )}
      </div>
      {description && !error && (
        <span className="text-[11px] text-slate-400 dark:text-slate-500 leading-tight">
          {description}
        </span>
      )}
      {error && (
        <span className="text-[11px] text-rose-500 leading-tight">
          {error}
        </span>
      )}
    </div>
  );
});
Input.displayName = 'Input';

/* ── 3. Chip 标签胶囊组件 ── */
export interface ChipProps extends React.HTMLAttributes<HTMLDivElement> {
  variant?: 'solid' | 'flat' | 'dot' | 'bordered';
  color?: 'default' | 'primary' | 'secondary' | 'warning' | 'danger' | 'success';
  size?: 'sm' | 'md';
  startContent?: React.ReactNode;
  onClose?: () => void;
}

export const Chip: React.FC<ChipProps> = ({
  children,
  className = '',
  variant: _variant = 'flat',
  color = 'default',
  size = 'md',
  startContent,
  onClose,
  ...props
}) => {
  const sizeClasses = {
    sm: 'h-5 px-2 text-[10px] gap-1',
    md: 'h-6 px-2.5 text-xs gap-1.5',
  }[size];

  const colorStyles = {
    default: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-300 border-slate-200 dark:border-slate-700',
    primary: 'bg-blue-50 text-blue-700 dark:bg-blue-950/60 dark:text-blue-300 border-blue-200 dark:border-blue-800/50',
    secondary: 'bg-purple-50 text-purple-700 dark:bg-purple-950/60 dark:text-purple-300 border-purple-200 dark:border-purple-800/50',
    warning: 'bg-amber-50 text-amber-700 dark:bg-amber-950/60 dark:text-amber-300 border-amber-200 dark:border-amber-800/50',
    danger: 'bg-rose-50 text-rose-700 dark:bg-rose-950/60 dark:text-rose-300 border-rose-200 dark:border-rose-800/50',
    success: 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300 border-emerald-200 dark:border-emerald-800/50',
  }[color];

  return (
    <div
      className={`
        inline-flex items-center rounded-lg border font-medium select-none
        ${sizeClasses}
        ${colorStyles}
        ${className}
      `}
      {...props}
    >
      {startContent}
      <span>{children}</span>
      {onClose && (
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            onClose();
          }}
          className="ml-0.5 rounded hover:bg-black/10 dark:hover:bg-white/10 p-0.5 transition-colors cursor-pointer"
        >
          <X className="h-3 w-3" />
        </button>
      )}
    </div>
  );
};

/* ── 4. Card 卡片容器组件 ── */
export interface CardProps extends React.HTMLAttributes<HTMLDivElement> {
  isPressable?: boolean;
  onPress?: () => void;
}

export const Card = forwardRef<HTMLDivElement, CardProps>(({
  children,
  className = '',
  isPressable = false,
  onPress,
  onClick,
  ...props
}, ref) => {
  return (
    <div
      ref={ref}
      onClick={(e) => {
        if (onPress) onPress();
        if (onClick) onClick(e);
      }}
      className={`
        rounded-2xl border border-slate-200 dark:border-slate-800/80
        bg-white/80 dark:bg-slate-900/80 backdrop-blur-sm shadow-sm
        transition-all duration-200
        ${isPressable ? 'cursor-pointer hover:border-blue-500/40 hover:shadow-md active:scale-[0.99]' : ''}
        ${className}
      `}
      {...props}
    >
      {children}
    </div>
  );
});
Card.displayName = 'Card';

/* ── 5. Modal 弹窗组件 ── */
export interface ModalProps {
  isOpen: boolean;
  onOpenChange?: (open: boolean) => void;
  onClose?: () => void;
  size?: 'sm' | 'md' | 'lg' | 'xl' | '2xl' | '3xl' | '4xl' | '5xl' | 'full';
  className?: string;
  children: React.ReactNode;
}

export const Modal: React.FC<ModalProps> = ({
  isOpen,
  onOpenChange,
  onClose,
  size = 'md',
  className = '',
  children,
}) => {
  const handleClose = useCallback(() => {
    if (onClose) onClose();
    if (onOpenChange) onOpenChange(false);
  }, [onClose, onOpenChange]);

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape' && isOpen) {
        handleClose();
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, handleClose]);

  if (!isOpen) return null;

  const sizeClasses = {
    sm: 'max-w-sm',
    md: 'max-w-md',
    lg: 'max-w-lg',
    xl: 'max-w-xl',
    '2xl': 'max-w-2xl',
    '3xl': 'max-w-3xl',
    '4xl': 'max-w-4xl',
    '5xl': 'max-w-6xl',
    full: 'max-w-[96vw] w-full',
  }[size];

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      {/* 遮罩背景 */}
      <div
        className="fixed inset-0 bg-black/60 backdrop-blur-xs transition-opacity animate-in fade-in"
        onClick={handleClose}
      />
      {/* 内容卡片 */}
      <div
        className={`relative z-10 w-full ${sizeClasses} rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-2xl animate-in zoom-in-95 duration-150 ${className.includes('p-') ? '' : 'p-6'} ${className}`}
      >
        {children}
      </div>
    </div>
  );
};

export const ModalContent: React.FC<{ children: React.ReactNode; className?: string }> = ({ children, className = '' }) => (
  <div className={className}>{children}</div>
);
export const ModalHeader: React.FC<{ children: React.ReactNode; className?: string }> = ({ children, className = '' }) => (
  <div className={`mb-3 text-lg font-bold text-slate-900 dark:text-slate-100 ${className}`}>{children}</div>
);
export const ModalBody: React.FC<{ children: React.ReactNode; className?: string }> = ({ children, className = '' }) => (
  <div className={`mb-6 text-sm text-slate-600 dark:text-slate-300 space-y-2 ${className}`}>{children}</div>
);
export const ModalFooter: React.FC<{ children: React.ReactNode; className?: string }> = ({ children, className = '' }) => (
  <div className={`flex justify-end gap-2 ${className}`}>{children}</div>
);

/* ── 6. Select 下拉选择组件 ── */
export interface SelectProps {
  id?: string;
  label?: string;
  size?: 'sm' | 'md' | 'lg';
  selectedKeys?: Set<string> | string[];
  onSelectionChange?: (keys: Set<string>) => void;
  children: React.ReactNode;
  className?: string;
}

export const Select: React.FC<SelectProps> = ({
  id,
  label,
  selectedKeys,
  onSelectionChange,
  children,
  className = '',
}) => {
  const currentValue = selectedKeys ? Array.from(selectedKeys)[0] || '' : '';

  // 提取 SelectItem 的 key 与内容
  const items: { key: string; label: string }[] = [];
  React.Children.forEach(children, (child) => {
    if (React.isValidElement<{ value?: string; children?: React.ReactNode }>(child)) {
      items.push({
        key: String(child.key ?? child.props.value ?? child.props.children ?? ''),
        label: String(child.props.children ?? child.props.value ?? child.key ?? ''),
      });
    }
  });

  return (
    <div className={`flex flex-col gap-1 w-full ${className}`}>
      {label && (
        <label htmlFor={id} className="text-xs font-medium text-slate-700 dark:text-slate-300">
          {label}
        </label>
      )}
      <div className="relative">
        <select
          id={id}
          value={currentValue}
          onChange={(e) => {
            if (onSelectionChange) onSelectionChange(new Set([e.target.value]));
          }}
          className="
            h-9 w-full appearance-none rounded-xl border border-slate-300 dark:border-slate-800
            bg-white dark:bg-slate-900/90 px-3 pr-8 text-sm text-slate-900 dark:text-slate-100
            outline-none transition-all duration-150 focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20
            cursor-pointer
          "
        >
          {items.map((item) => (
            <option key={item.key} value={item.key} className="bg-white dark:bg-slate-900 text-slate-900 dark:text-slate-100">
              {item.label}
            </option>
          ))}
        </select>
        <ChevronDown className="pointer-events-none absolute right-2.5 top-1/2 -translate-y-1/2 h-4 w-4 text-slate-400" />
      </div>
    </div>
  );
};

export const SelectItem: React.FC<{ key?: string; value?: string; children: React.ReactNode }> = ({ children }) => (
  <>{children}</>
);

/* ── 7. Spacer 占位组件 ── */
export const Spacer: React.FC<{ y?: number; x?: number }> = ({ y = 2, x = 0 }) => (
  <div style={{ height: `${y * 4}px`, width: `${x * 4}px` }} />
);

/* ── 8. Spinner 加载指示器组件 ── */
export interface SpinnerProps {
  size?: 'sm' | 'md' | 'lg';
  label?: string;
  className?: string;
}

export const Spinner: React.FC<SpinnerProps> = ({ size = 'md', label, className = '' }) => {
  const sizeClass = {
    sm: 'h-4 w-4',
    md: 'h-6 w-6',
    lg: 'h-8 w-8',
  }[size];

  return (
    <div className={`flex flex-col items-center justify-center gap-2 ${className}`}>
      <Loader2 className={`${sizeClass} animate-spin text-blue-500`} />
      {label && <span className="text-xs text-slate-500 dark:text-slate-400">{label}</span>}
    </div>
  );
};

/* ── 9. Avatar 头像组件 ── */
export interface AvatarProps {
  src?: string;
  name?: string;
  size?: 'sm' | 'md' | 'lg';
  className?: string;
}

export const Avatar: React.FC<AvatarProps> = ({ src, name = '', size = 'md', className = '' }) => {
  const sizeClasses = {
    sm: 'h-7 w-7 text-xs',
    md: 'h-9 w-9 text-sm',
    lg: 'h-11 w-11 text-base',
  }[size];

  const initial = name ? name[0].toUpperCase() : '?';

  return (
    <div className={`relative inline-flex items-center justify-center overflow-hidden rounded-full bg-slate-200 dark:bg-slate-700 text-slate-700 dark:text-slate-200 font-semibold shrink-0 select-none ${sizeClasses} ${className}`}>
      {src ? (
        <img src={src} alt={name} className="h-full w-full object-cover" />
      ) : (
        <span>{initial}</span>
      )}
    </div>
  );
};

/* ── 10. Tooltip 气泡提示组件 ── */
export interface TooltipProps {
  content: React.ReactNode;
  children: React.ReactElement;
  placement?: 'top' | 'bottom' | 'bottom-start' | 'bottom-end' | 'left' | 'right';
  className?: string;
}

export const Tooltip: React.FC<TooltipProps> = ({ content, children, placement = 'top', className = '' }) => {
  const [visible, setVisible] = useState(false);
  const triggerRef = useRef<HTMLDivElement>(null);
  const [computedPlacement, setComputedPlacement] = useState(placement);

  const handleMouseEnter = () => {
    // 智能视窗边界检测：若元素距离窗口顶部小于 44px 且原配置向上，则自动翻转为向下弹出，杜绝遮挡或截断
    if (triggerRef.current) {
      const rect = triggerRef.current.getBoundingClientRect();
      if (rect.top < 44 && placement.startsWith('top')) {
        setComputedPlacement('bottom');
      } else {
        setComputedPlacement(placement);
      }
    }
    setVisible(true);
  };

  const getPlacementClass = () => {
    switch (computedPlacement) {
      case 'bottom':
        return 'top-full left-1/2 -translate-x-1/2 mt-1.5';
      case 'bottom-start':
        return 'top-full left-0 mt-1.5';
      case 'bottom-end':
        return 'top-full right-0 mt-1.5';
      case 'left':
        return 'right-full top-1/2 -translate-y-1/2 mr-1.5';
      case 'right':
        return 'left-full top-1/2 -translate-y-1/2 ml-1.5';
      case 'top':
      default:
        return 'bottom-full left-1/2 -translate-x-1/2 mb-1.5';
    }
  };

  return (
    <div
      ref={triggerRef}
      className={`relative inline-flex ${className}`}
      onMouseEnter={handleMouseEnter}
      onMouseLeave={() => setVisible(false)}
    >
      {children}
      {visible && content && (
        <div
          className={`absolute ${getPlacementClass()} px-2.5 py-1 rounded-lg bg-slate-900/90 dark:bg-[#161b22]/95 text-slate-100 dark:text-[#e6edf3] border border-white/10 dark:border-[#30363d] backdrop-blur-md text-[11px] font-medium shadow-xl whitespace-nowrap z-50 pointer-events-none animate-in fade-in zoom-in-95 duration-100`}
        >
          {content}
        </div>
      )}
    </div>
  );
};

/* ── 11. Dropdown 下拉菜单组件 ── */
export interface DropdownProps {
  children: React.ReactNode;
}

interface DropdownContextType {
  isOpen: boolean;
  setIsOpen: React.Dispatch<React.SetStateAction<boolean>>;
}

const DropdownContext = React.createContext<DropdownContextType>({
  isOpen: false,
  setIsOpen: () => {},
});

export const Dropdown: React.FC<DropdownProps> = ({ children }) => {
  const [isOpen, setIsOpen] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setIsOpen(false);
      }
    };
    if (isOpen) {
      document.addEventListener('mousedown', handleClickOutside);
    }
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, [isOpen]);

  return (
    <DropdownContext.Provider value={{ isOpen, setIsOpen }}>
      <div ref={containerRef} className="relative inline-block">
        {children}
      </div>
    </DropdownContext.Provider>
  );
};

export const DropdownTrigger: React.FC<{ children: React.ReactElement<{ onClick?: React.MouseEventHandler }> }> = ({ children }) => {
  const { isOpen, setIsOpen } = React.useContext(DropdownContext);
  return React.cloneElement(children, {
    onClick: (e: React.MouseEvent) => {
      e.stopPropagation();
      setIsOpen(!isOpen);
      if (children.props.onClick) children.props.onClick(e);
    },
  });
};

export interface DropdownMenuProps {
  children: React.ReactNode;
  'aria-label'?: string;
  placement?: 'bottom-end' | 'top-end' | 'bottom-start' | 'top-start';
  className?: string;
}

export const DropdownMenu: React.FC<DropdownMenuProps> = ({
  children,
  placement = 'bottom-end',
  className = '',
}) => {
  const { isOpen } = React.useContext(DropdownContext);
  if (!isOpen) return null;

  const placementClasses = {
    'bottom-end': 'top-full right-0 mt-1.5',
    'bottom-start': 'top-full left-0 mt-1.5',
    'top-end': 'bottom-full right-0 mb-1.5',
    'top-start': 'bottom-full left-0 mb-1.5',
  }[placement];

  return (
    <div
      className={`absolute w-52 rounded-xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-1 shadow-xl z-50 animate-in fade-in zoom-in-95 duration-100 ${placementClasses} ${className}`}
    >
      {children}
    </div>
  );
};

export const DropdownItem: React.FC<{
  children: React.ReactNode;
  startContent?: React.ReactNode;
  color?: 'default' | 'danger';
  className?: string;
  onPress?: () => void;
}> = ({ children, startContent, color = 'default', className = '', onPress }) => {
  const { setIsOpen } = React.useContext(DropdownContext);

  const colorStyles = color === 'danger'
    ? 'text-rose-600 hover:bg-rose-50 dark:hover:bg-rose-950/50'
    : 'text-slate-700 dark:text-slate-200 hover:bg-slate-100 dark:hover:bg-slate-800';

  return (
    <button
      type="button"
      onClick={() => {
        setIsOpen(false);
        if (onPress) onPress();
      }}
      className={`flex items-center gap-2 w-full px-3 py-1.5 rounded-lg text-xs font-medium transition-colors text-left cursor-pointer ${colorStyles} ${className}`}
    >
      {startContent}
      <span>{children}</span>
    </button>
  );
};
