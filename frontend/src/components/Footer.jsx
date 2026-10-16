import React from 'react';
import { Link } from 'react-router-dom';
import { Tractor, Heart, ArrowUpRight, ShieldCheck, Mail, Phone, MapPin } from 'lucide-react';

const Footer = () => {
  return (
    <footer className="bg-forest-900 text-sage-200 border-t border-forest-800 pt-16 pb-12">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="grid grid-cols-1 md:grid-cols-4 gap-12 pb-12 border-b border-forest-800/80">
          {/* Brand info */}
          <div className="space-y-4 md:col-span-1">
            <Link to="/" className="flex items-center gap-3">
              <div className="w-9 h-9 rounded-xl bg-lime-accent flex items-center justify-center text-forest-900 font-bold shadow-glow-lime">
                <Tractor className="w-5 h-5 text-forest-900" />
              </div>
              <span className="font-display font-black text-2xl tracking-tight text-ivory">
                TERRA<span className="text-lime-accent">.</span>
              </span>
            </Link>
            <p className="text-sm text-sage-300 leading-relaxed">
              Democratizing high-grade agricultural mechanization. Connecting modern equipment owners with progressive growers across India.
            </p>
            <div className="flex items-center gap-2 text-xs font-semibold text-lime-accent">
              <ShieldCheck className="w-4 h-4" />
              Verified Operators & Machinery
            </div>
          </div>

          {/* Equipment Categories */}
          <div>
            <h4 className="font-display text-sm font-bold uppercase tracking-wider text-ivory mb-4">
              Machinery
            </h4>
            <ul className="space-y-2.5 text-sm">
              <li>
                <Link to="/equipment?category=TRACTOR" className="hover:text-lime-accent transition">
                  Tractors & High-HP Rigs
                </Link>
              </li>
              <li>
                <Link to="/equipment?category=HARVESTER" className="hover:text-lime-accent transition">
                  Combine Harvesters
                </Link>
              </li>
              <li>
                <Link to="/equipment?category=ROTAVATOR" className="hover:text-lime-accent transition">
                  Rotary Tillers & Bed Preps
                </Link>
              </li>
              <li>
                <Link to="/equipment?category=SEED_DRILL" className="hover:text-lime-accent transition">
                  Precision Seed Drills
                </Link>
              </li>
              <li>
                <Link to="/equipment?category=SPRAYER" className="hover:text-lime-accent transition">
                  Boom Sprayers & Drones
                </Link>
              </li>
            </ul>
          </div>

          {/* Quick Links */}
          <div>
            <h4 className="font-display text-sm font-bold uppercase tracking-wider text-ivory mb-4">
              Platform
            </h4>
            <ul className="space-y-2.5 text-sm">
              <li>
                <Link to="/equipment" className="hover:text-lime-accent transition">
                  Browse All Equipment
                </Link>
              </li>
              <li>
                <Link to="/register?role=EQUIPMENT_OWNER" className="hover:text-lime-accent transition">
                  List Your Fleet
                </Link>
              </li>
              <li>
                <Link to="/login" className="hover:text-lime-accent transition">
                  Farmer Portal
                </Link>
              </li>
              <li>
                <a href="#how-it-works" className="hover:text-lime-accent transition">
                  Safety & Escrow Process
                </a>
              </li>
            </ul>
          </div>

          {/* Hub & Contact */}
          <div className="space-y-3">
            <h4 className="font-display text-sm font-bold uppercase tracking-wider text-ivory mb-4">
              Agritech Dispatch
            </h4>
            <div className="flex items-start gap-2.5 text-sm text-sage-300">
              <MapPin className="w-4 h-4 text-lime-accent shrink-0 mt-0.5" />
              <span>National Agricultural Mechanization Network, Punjab & Haryana Hub</span>
            </div>
            <div className="flex items-center gap-2.5 text-sm text-sage-300">
              <Phone className="w-4 h-4 text-lime-accent shrink-0" />
              <span>+91 (1800) 244-TERRA</span>
            </div>
            <div className="flex items-center gap-2.5 text-sm text-sage-300">
              <Mail className="w-4 h-4 text-lime-accent shrink-0" />
              <span>dispatch@terra-ag.in</span>
            </div>
          </div>
        </div>

        {/* Bottom bar */}
        <div className="pt-8 flex flex-col sm:flex-row items-center justify-between text-xs text-sage-300/80 gap-4">
          <p>© {new Date().getFullYear()} Terra Agricultural Technologies Ltd. All rights reserved.</p>
          <div className="flex items-center gap-6">
            <span>Powered by Spring Boot 3.5 & PostgreSQL</span>
            <span className="w-1.5 h-1.5 rounded-full bg-emerald-700"></span>
            <span>Built with precision for Indian farmers</span>
          </div>
        </div>
      </div>
    </footer>
  );
};

export default Footer;
